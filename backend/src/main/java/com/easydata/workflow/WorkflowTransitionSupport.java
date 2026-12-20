package com.easydata.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.easydata.common.ResultCode;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.WfActionLog;
import com.easydata.entity.WfCcRecord;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.WfActionLogMapper;
import com.easydata.mapper.WfCcRecordMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.service.SysMessageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 审批流节点推进、任务生成、抄送分发与终态释放核心协作器
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class WorkflowTransitionSupport {

    private final WfInstanceMapper wfInstanceMapper;
    private final WfTaskMapper wfTaskMapper;
    private final WfCcRecordMapper wfCcRecordMapper;
    private final WfActionLogMapper wfActionLogMapper;
    private final DataRequestMapper dataRequestMapper;
    private final DataExportRecordMapper dataExportRecordMapper;
    private final WorkflowAssigneeResolver assigneeResolver;
    private final SysMessageService sysMessageService;
    private final ObjectMapper objectMapper;

    public WorkflowTransitionSupport(WfInstanceMapper wfInstanceMapper,
                                     WfTaskMapper wfTaskMapper,
                                     WfCcRecordMapper wfCcRecordMapper,
                                     WfActionLogMapper wfActionLogMapper,
                                     DataRequestMapper dataRequestMapper,
                                     DataExportRecordMapper dataExportRecordMapper,
                                     WorkflowAssigneeResolver assigneeResolver,
                                     SysMessageService sysMessageService,
                                     ObjectMapper objectMapper) {
        this.wfInstanceMapper = wfInstanceMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.wfCcRecordMapper = wfCcRecordMapper;
        this.wfActionLogMapper = wfActionLogMapper;
        this.dataRequestMapper = dataRequestMapper;
        this.dataExportRecordMapper = dataExportRecordMapper;
        this.assigneeResolver = assigneeResolver;
        this.sysMessageService = sysMessageService;
        this.objectMapper = objectMapper;
    }

    /**
     * 确定性推进流程：优先处理 RETURN_TO_CURRENT 回跳，再按树结构顺序推进，自动穿过 CC / AUTO_PASS 节点
     */
    public void advanceFromNode(WfInstance instance, FlowNode root, String fromNodeId, DataRequest request) {
        Map<String, Object> formValues = parseMap(instance.getFormSnapshotJson());
        Map<String, List<Long>> selectedAssignees = parseSelectedAssignees(instance.getSelectedAssigneesJson());

        // 若存在 RETURN_TO_CURRENT 回跳节点且并非从 START 重新发起，直接跳回目标节点并清空标记
        if (StringUtils.hasText(instance.getReturnResumeNodeId())
                && !FlowNode.TYPE_START.equalsIgnoreCase(fromNodeId)
                && !fromNodeId.equals(root.getNodeId())) {
            String resumeId = instance.getReturnResumeNodeId();
            FlowNode resumeNode = WorkflowTreeUtils.findNodeById(root, resumeId);
            instance.setReturnResumeNodeId(null);
            if (resumeNode != null) {
                enterConcreteNode(instance, root, resumeNode, request, formValues, selectedAssignees);
                return;
            }
        }

        Set<String> guardVisited = new HashSet<>();
        String cursorId = fromNodeId;
        while (true) {
            FlowNode next = WorkflowTreeUtils.findNextNode(root, cursorId, formValues);
            if (next == null) {
                finishInstance(instance, request);
                return;
            }
            if (!guardVisited.add(next.getNodeId())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "流程推进检测到循环节点：" + next.getNodeId());
            }
            boolean stopped = enterConcreteNode(instance, root, next, request, formValues, selectedAssignees);
            if (stopped) {
                return;
            }
            cursorId = next.getNodeId();
        }
    }

    /**
     * 进入指定具体节点（APPROVER / EXPORT / CC）；返回 true 表示停在该节点等待人工处理，false 表示已自动跳过可继续推进
     */
    public boolean enterConcreteNode(WfInstance instance,
                                     FlowNode root,
                                     FlowNode node,
                                     DataRequest request,
                                     Map<String, Object> formValues,
                                     Map<String, List<Long>> selectedAssignees) {
        String type = node.getNodeType() == null ? "" : node.getNodeType().toUpperCase();
        if (FlowNode.TYPE_CC.equals(type)) {
            handleCcNode(instance, node, request);
            return false;
        }
        if (FlowNode.TYPE_APPROVER.equals(type)) {
            return enterApproverNode(instance, node, request, formValues, selectedAssignees);
        }
        if (FlowNode.TYPE_EXPORT.equals(type)) {
            return enterExportNode(instance, node, request, formValues, selectedAssignees);
        }
        return false;
    }

    private void handleCcNode(WfInstance instance, FlowNode node, DataRequest request) {
        List<Long> ccUsers = assigneeResolver.resolveCcUserIds(node, instance.getStarterId(), instance.getStarterDeptId());
        for (Long uid : ccUsers) {
            WfCcRecord cc = new WfCcRecord();
            cc.setInstanceId(instance.getId());
            cc.setRoundNo(instance.getRoundNo());
            cc.setNodeId(node.getNodeId());
            cc.setNodeName(node.getNodeName());
            cc.setUserId(uid);
            cc.setIsRead(0);
            wfCcRecordMapper.insert(cc);
        }
        if (!ccUsers.isEmpty()) {
            notifyUsers(ccUsers,
                    "提数工单抄送提醒",
                    "工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 在节点【" + node.getNodeName() + "】抄送给您。",
                    "notice", "/request/todo?tab=cc");
        }
        writeActionLog(instance.getId(), instance.getRoundNo(), null, node.getNodeId(), null,
                0L, "SKIP", null, "SKIPPED", "抄送节点自动完成（抄送 " + ccUsers.size() + " 人）");
    }

    private boolean enterApproverNode(WfInstance instance,
                                      FlowNode node,
                                      DataRequest request,
                                      Map<String, Object> formValues,
                                      Map<String, List<Long>> selectedAssignees) {
        List<Long> assignees = assigneeResolver.resolveApproverIds(
                node, instance.getStarterId(), instance.getStarterDeptId(), formValues, selectedAssignees);
        if (assignees.isEmpty()) {
            String emptyPolicy = node.configString("emptyPolicy", "BLOCK").toUpperCase();
            if ("AUTO_PASS".equals(emptyPolicy)) {
                writeActionLog(instance.getId(), instance.getRoundNo(), null, node.getNodeId(), null,
                        0L, "AUTO_PASS", null, "SKIPPED", "审批人为空，按策略自动通过");
                return false;
            }
            if ("TRANSFER_ADMIN".equals(emptyPolicy)) {
                assignees = assigneeResolver.filterActiveUserIds(node.configLongList("fallbackUserIds"));
            }
            if (assignees.isEmpty()) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        "审批节点【" + node.getNodeName() + "】未匹配到有效审批人，流程推进被阻断");
            }
        }

        String multiMode = node.configString("multiMode", "OR").toUpperCase();
        Integer timeoutHours = node.configInt("timeoutHours", null);
        LocalDateTime dueTime = (timeoutHours != null && timeoutHours > 0)
                ? LocalDateTime.now().plusHours(timeoutHours) : null;

        List<Long> pendingNotifyUsers = new java.util.ArrayList<>();
        for (int i = 0; i < assignees.size(); i++) {
            Long uid = assignees.get(i);
            boolean activeNow = !"SEQ".equals(multiMode) || i == 0;
            WfTask task = new WfTask();
            task.setInstanceId(instance.getId());
            task.setRoundNo(instance.getRoundNo());
            task.setNodeId(node.getNodeId());
            task.setNodeName(node.getNodeName());
            task.setNodeType(FlowNode.TYPE_APPROVER);
            task.setAssigneeId(uid);
            task.setMultiMode(multiMode);
            task.setSeqNo(i + 1);
            task.setStatus(activeNow ? "PENDING" : "WAITING");
            task.setDueTime(dueTime);
            wfTaskMapper.insert(task);
            if (activeNow) {
                pendingNotifyUsers.add(uid);
            }
        }

        instance.setCurrentNodeId(node.getNodeId());
        instance.setStatus("RUNNING");
        wfInstanceMapper.updateById(instance);
        updateRequestStatus(request, "APPROVING");

        notifyUsers(pendingNotifyUsers,
                "待办审批提醒",
                "您有新的提数申请待审批：【" + request.getTitle() + "】(" + request.getRequestNo() + ")，当前节点：" + node.getNodeName(),
                "todo", "/request/todo");
        return true;
    }

    private boolean enterExportNode(WfInstance instance,
                                    FlowNode node,
                                    DataRequest request,
                                    Map<String, Object> formValues,
                                    Map<String, List<Long>> selectedAssignees) {
        String dispatchMode = node.configString("dispatchMode", "CLAIM_POOL").toUpperCase();
        if ("CLAIM_POOL".equals(dispatchMode)) {
            List<Long> roleIds = node.configLongList("roleIds");
            WfTask task = new WfTask();
            task.setInstanceId(instance.getId());
            task.setRoundNo(instance.getRoundNo());
            task.setNodeId(node.getNodeId());
            task.setNodeName(node.getNodeName());
            task.setNodeType(FlowNode.TYPE_EXPORT);
            task.setAssigneeId(null);
            task.setCandidateRoleIds(toJson(roleIds));
            task.setMultiMode("OR");
            task.setSeqNo(1);
            task.setStatus("PENDING");
            wfTaskMapper.insert(task);

            instance.setCurrentNodeId(node.getNodeId());
            instance.setStatus("RUNNING");
            wfInstanceMapper.updateById(instance);
            updateRequestStatus(request, "WAIT_EXPORT");

            List<Long> candidateUsers = assigneeResolver.findActiveUserIdsByRoleIds(roleIds);
            notifyUsers(candidateUsers,
                    "导出任务池待认领提醒",
                    "工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 已进入导出任务池，节点：" + node.getNodeName(),
                    "todo", "/export/tasks");
            return true;
        }

        List<Long> assignees = assigneeResolver.resolveExportAssigneeIds(node, formValues, selectedAssignees);
        if (assignees.isEmpty()) {
            String emptyPolicy = node.configString("emptyPolicy", "TRANSFER_ADMIN").toUpperCase();
            if ("AUTO_PASS".equals(emptyPolicy)) {
                writeActionLog(instance.getId(), instance.getRoundNo(), null, node.getNodeId(), null,
                        0L, "AUTO_PASS", null, "SKIPPED", "导出节点未匹配人员，按策略跳过");
                return false;
            }
            if ("TRANSFER_ADMIN".equals(emptyPolicy)) {
                assignees = assigneeResolver.filterActiveUserIds(node.configLongList("fallbackUserIds"));
            }
            if (assignees.isEmpty()) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        "导出节点【" + node.getNodeName() + "】未匹配到有效导出人，流程推进被阻断");
            }
        }

        Long targetOperator = assignees.get(0);
        WfTask task = new WfTask();
        task.setInstanceId(instance.getId());
        task.setRoundNo(instance.getRoundNo());
        task.setNodeId(node.getNodeId());
        task.setNodeName(node.getNodeName());
        task.setNodeType(FlowNode.TYPE_EXPORT);
        task.setAssigneeId(targetOperator);
        task.setMultiMode("OR");
        task.setSeqNo(1);
        task.setStatus("PENDING");
        wfTaskMapper.insert(task);

        instance.setCurrentNodeId(node.getNodeId());
        instance.setStatus("RUNNING");
        wfInstanceMapper.updateById(instance);
        updateRequestStatus(request, "WAIT_EXPORT");

        notifyUsers(List.of(targetOperator),
                "数据导出待办提醒",
                "工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 已指派由您执行数据导出，节点：" + node.getNodeName(),
                "todo", "/export/tasks");
        return true;
    }

    /**
     * 流程到达终点 END：统一释放全部 PENDING_REVIEW 导出文件，按是否存在导出记录设置工单终态
     */
    private void finishInstance(WfInstance instance, DataRequest request) {
        LocalDateTime now = LocalDateTime.now();
        instance.setCurrentNodeId("END");
        instance.setStatus("COMPLETED");
        instance.setReturnResumeNodeId(null);
        instance.setFinishTime(now);
        wfInstanceMapper.updateById(instance);

        List<DataExportRecord> exports = dataExportRecordMapper.selectList(
                new LambdaQueryWrapper<DataExportRecord>()
                        .eq(DataExportRecord::getRequestId, request.getId())
                        .eq(DataExportRecord::getJobStatus, "SUCCESS"));

        int releasedPending = 0;
        for (DataExportRecord rec : exports) {
            if ("PENDING_REVIEW".equalsIgnoreCase(rec.getReleaseStatus())) {
                rec.setReleaseStatus("RELEASED");
                if (rec.getExpireTime() == null) {
                    rec.setExpireTime(now.plusDays(7));
                }
                dataExportRecordMapper.updateById(rec);
                releasedPending++;
            }
        }

        String finalReqStatus = exports.isEmpty() ? "COMPLETED" : "WAIT_DOWNLOAD";
        updateRequestStatus(request, finalReqStatus);

        writeActionLog(instance.getId(), instance.getRoundNo(), null, "END", null,
                0L, "FINISH", "RUNNING", "COMPLETED",
                releasedPending > 0 ? "流程办结，已统一开放 " + releasedPending + " 份待复核导出文件下载" : "流程办结");

        notifyUsers(List.of(request.getApplicantId()),
                exports.isEmpty() ? "提数审批流程已完成" : "数据导出结果已开放下载",
                "您的提数申请【" + request.getTitle() + "】(" + request.getRequestNo() + ") 已全部办结"
                        + (exports.isEmpty() ? "。" : "，请及时前往下载。"),
                "notice", "/request/my");
    }

    public void updateTaskStatusOptimistic(WfTask task, String expectedStatus, String newStatus, String comment) {
        int rows = wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                .eq(WfTask::getId, task.getId())
                .eq(WfTask::getStatus, expectedStatus)
                .eq(WfTask::getVersion, task.getVersion())
                .set(WfTask::getStatus, newStatus)
                .set(WfTask::getComment, comment)
                .set(WfTask::getHandleTime, LocalDateTime.now())
                .setSql("version = version + 1"));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "任务已被其他人处理或状态已变更，请刷新后重试");
        }
    }

    public void cancelActiveTasks(Long instanceId, Long excludeTaskId, String nodeIdOrNull) {
        LambdaUpdateWrapper<WfTask> wrapper = new LambdaUpdateWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instanceId)
                .in(WfTask::getStatus, List.of("PENDING", "WAITING"))
                .set(WfTask::getStatus, "CANCELED")
                .set(WfTask::getHandleTime, LocalDateTime.now());
        if (excludeTaskId != null) {
            wrapper.ne(WfTask::getId, excludeTaskId);
        }
        if (StringUtils.hasText(nodeIdOrNull)) {
            wrapper.eq(WfTask::getNodeId, nodeIdOrNull);
        }
        wfTaskMapper.update(null, wrapper);
    }

    public void updateRequestStatus(DataRequest request, String status) {
        if (request == null) {
            return;
        }
        request.setStatus(status);
        dataRequestMapper.updateById(request);
    }

    public void writeActionLog(Long instanceId, Integer roundNo, Long taskId, String nodeId, String targetNodeId,
                               Long operatorId, String action, String fromStatus, String toStatus, String comment) {
        WfActionLog log = new WfActionLog();
        log.setInstanceId(instanceId);
        log.setRoundNo(roundNo);
        log.setTaskId(taskId);
        log.setNodeId(nodeId);
        log.setTargetNodeId(targetNodeId);
        log.setOperatorId(operatorId != null ? operatorId : 0L);
        log.setAction(action);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setComment(comment);
        wfActionLogMapper.insert(log);
    }

    public void notifyUsers(List<Long> userIds, String title, String content, String category, String actionPath) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        try {
            sysMessageService.sendSystemNotification(title, content, category, userIds, actionPath);
        } catch (Exception ignored) {
            // 站内消息分发异常不阻断主状态机事务
        }
    }

    public Map<String, Object> parseMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public Map<String, List<Long>> parseSelectedAssignees(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, List<Long>>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public String toJson(Object obj) {
        if (obj == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
