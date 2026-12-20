package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.ResultCode;
import com.easydata.dto.WfPreviewNodesDTO;
import com.easydata.dto.WfTaskAddSignDTO;
import com.easydata.dto.WfTaskHandleDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfCcRecord;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.entity.WfVersion;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfCcRecordMapper;
import com.easydata.mapper.WfDefinitionMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.mapper.WfVersionMapper;
import com.easydata.security.DataScopeService;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.WfDefinitionService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.WfCcRecordVO;
import com.easydata.vo.WfPreviewNodeVO;
import com.easydata.vo.WfReturnTargetVO;
import com.easydata.vo.WfTaskVO;
import com.easydata.vo.WfTimelineVO;
import com.easydata.workflow.FlowNode;
import com.easydata.workflow.WorkflowAssigneeResolver;
import com.easydata.workflow.WorkflowQueryHelper;
import com.easydata.workflow.WorkflowTransitionSupport;
import com.easydata.workflow.WorkflowTreeUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 自研轻量节点树审批流运行时引擎服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class WorkflowEngineServiceImpl implements WorkflowEngineService {

    private final WfDefinitionMapper wfDefinitionMapper;
    private final WfVersionMapper wfVersionMapper;
    private final WfInstanceMapper wfInstanceMapper;
    private final WfTaskMapper wfTaskMapper;
    private final WfCcRecordMapper wfCcRecordMapper;
    private final DataRequestMapper dataRequestMapper;
    private final DataExportRecordMapper dataExportRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final WfDefinitionService wfDefinitionService;
    private final DataScopeService dataScopeService;
    private final WorkflowAssigneeResolver assigneeResolver;
    private final WorkflowTransitionSupport transitionSupport;
    private final WorkflowQueryHelper queryHelper;
    private final ObjectMapper objectMapper;

    public WorkflowEngineServiceImpl(WfDefinitionMapper wfDefinitionMapper,
                                     WfVersionMapper wfVersionMapper,
                                     WfInstanceMapper wfInstanceMapper,
                                     WfTaskMapper wfTaskMapper,
                                     WfCcRecordMapper wfCcRecordMapper,
                                     DataRequestMapper dataRequestMapper,
                                     DataExportRecordMapper dataExportRecordMapper,
                                     SysUserMapper sysUserMapper,
                                     SysRoleMapper sysRoleMapper,
                                     WfDefinitionService wfDefinitionService,
                                     DataScopeService dataScopeService,
                                     WorkflowAssigneeResolver assigneeResolver,
                                     WorkflowTransitionSupport transitionSupport,
                                     WorkflowQueryHelper queryHelper,
                                     ObjectMapper objectMapper) {
        this.wfDefinitionMapper = wfDefinitionMapper;
        this.wfVersionMapper = wfVersionMapper;
        this.wfInstanceMapper = wfInstanceMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.wfCcRecordMapper = wfCcRecordMapper;
        this.dataRequestMapper = dataRequestMapper;
        this.dataExportRecordMapper = dataExportRecordMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.wfDefinitionService = wfDefinitionService;
        this.dataScopeService = dataScopeService;
        this.assigneeResolver = assigneeResolver;
        this.transitionSupport = transitionSupport;
        this.queryHelper = queryHelper;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<WfPreviewNodeVO> previewNodes(WfPreviewNodesDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String flowJson;
        if (dto.getFlowJson() != null && !dto.getFlowJson().isNull()) {
            flowJson = extractJsonText(dto.getFlowJson());
        } else {
            if (dto.getDefinitionId() == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "必须显式选择审批流程（definitionId 不能为空）");
            }
            WfDefinition def = wfDefinitionMapper.selectById(dto.getDefinitionId());
            if (def == null || !Integer.valueOf(1).equals(def.getStatus())) {
                throw new BusinessException(ResultCode.NOT_FOUND, "所选审批流程不存在或已停用");
            }
            WfVersion ver;
            if (dto.getVersionId() != null) {
                ver = wfVersionMapper.selectById(dto.getVersionId());
            } else {
                if (def.getPublishedVersionId() == null) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "所选流程尚未发布版本，暂无法发起");
                }
                ver = wfVersionMapper.selectById(def.getPublishedVersionId());
            }
            if (ver == null || !StringUtils.hasText(ver.getFlowJson())) {
                throw new BusinessException(ResultCode.NOT_FOUND, "未找到对应的流程版本快照");
            }
            flowJson = ver.getFlowJson();
        }
        FlowNode root = WorkflowTreeUtils.parse(flowJson, objectMapper);
        Map<String, Object> formValues = dto.getFormValues() != null ? dto.getFormValues() : Collections.emptyMap();
        List<FlowNode> path = WorkflowTreeUtils.simulatePath(root, formValues);
        return assigneeResolver.buildPreviewNodes(path, loginUser.getUserId(), loginUser.getDeptId(), formValues);
    }

    @Override
    public void validateInitiatorSelections(WfVersion version,
                                            Map<String, Object> formValues,
                                            Map<String, List<Long>> selectedAssignees) {
        assigneeResolver.validateInitiatorSelections(version, formValues, selectedAssignees);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfInstance startInstance(DataRequest request,
                                    WfDefinition definition,
                                    WfVersion version,
                                    Map<String, Object> formSnapshot,
                                    Map<String, List<Long>> selectedAssignees) {
        validateInitiatorSelections(version, formSnapshot, selectedAssignees);

        FlowNode root = WorkflowTreeUtils.parse(version.getFlowJson(), objectMapper);

        WfInstance instance = new WfInstance();
        instance.setRequestId(request.getId());
        instance.setDefinitionId(definition.getId());
        instance.setVersionId(version.getId());
        instance.setCurrentNodeId(root.getNodeId());
        instance.setRoundNo(1);
        instance.setStatus("RUNNING");
        instance.setStarterId(request.getApplicantId());
        instance.setStarterDeptId(request.getDeptId());
        instance.setSelectedAssigneesJson(transitionSupport.toJson(selectedAssignees != null ? selectedAssignees : Collections.emptyMap()));
        instance.setFormSnapshotJson(transitionSupport.toJson(formSnapshot != null ? formSnapshot : Collections.emptyMap()));
        wfInstanceMapper.insert(instance);

        transitionSupport.writeActionLog(instance.getId(), 1, null, root.getNodeId(), null,
                request.getApplicantId(), "SUBMIT", "DRAFT", "RUNNING", "提交提数申请");

        transitionSupport.advanceFromNode(instance, root, root.getNodeId(), request);
        return wfInstanceMapper.selectById(instance.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfInstance resubmitInstance(WfInstance instance,
                                       DataRequest request,
                                       WfVersion version,
                                       Map<String, Object> formSnapshot,
                                       Map<String, List<Long>> selectedAssignees) {
        validateInitiatorSelections(version, formSnapshot, selectedAssignees);

        FlowNode root = WorkflowTreeUtils.parse(version.getFlowJson(), objectMapper);
        String prevStatus = instance.getStatus();
        int nextRound = (instance.getRoundNo() == null ? 1 : instance.getRoundNo()) + 1;

        instance.setVersionId(version.getId());
        instance.setRoundNo(nextRound);
        instance.setCurrentNodeId(root.getNodeId());
        instance.setStatus("RUNNING");
        instance.setReturnResumeNodeId(null);
        instance.setFinishTime(null);
        instance.setSelectedAssigneesJson(transitionSupport.toJson(selectedAssignees != null ? selectedAssignees : Collections.emptyMap()));
        instance.setFormSnapshotJson(transitionSupport.toJson(formSnapshot != null ? formSnapshot : Collections.emptyMap()));
        wfInstanceMapper.updateById(instance);

        transitionSupport.writeActionLog(instance.getId(), nextRound, null, root.getNodeId(), null,
                request.getApplicantId(), "RESUBMIT", prevStatus, "RUNNING", "修改后重新提交申请");

        transitionSupport.advanceFromNode(instance, root, root.getNodeId(), request);
        return wfInstanceMapper.selectById(instance.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawInstance(Long requestId, Long operatorId, String comment) {
        WfInstance instance = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, requestId));
        if (instance == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到对应的审批流实例");
        }
        if (!Objects.equals(instance.getStarterId(), operatorId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅申请发起人可撤回工单");
        }
        if (!"RUNNING".equals(instance.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前流程状态不允许撤回：" + instance.getStatus());
        }
        long handledCount = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getRoundNo, instance.getRoundNo())
                .in(WfTask::getStatus, List.of("APPROVED", "REJECTED", "RETURNED", "DONE")));
        if (handledCount > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "已有审批或导出节点完成处理，无法直接撤回");
        }

        transitionSupport.cancelActiveTasks(instance.getId(), null, null);
        instance.setStatus("WITHDRAWN");
        instance.setFinishTime(LocalDateTime.now());
        wfInstanceMapper.updateById(instance);

        DataRequest req = dataRequestMapper.selectById(requestId);
        transitionSupport.updateRequestStatus(req, "WITHDRAWN");

        transitionSupport.writeActionLog(instance.getId(), instance.getRoundNo(), null,
                instance.getCurrentNodeId(), null, operatorId, "WITHDRAW", "RUNNING", "WITHDRAWN",
                StringUtils.hasText(comment) ? comment.trim() : "发起人主动撤回");
    }

    @Override
    public IPage<WfTaskVO> pageTodoTasks(Page<WfTaskVO> page, String keyword) {
        Long userId = SecurityUtils.getCurrentUserId();
        return queryApproverTasks(page, userId, List.of("PENDING"), keyword);
    }

    @Override
    public IPage<WfTaskVO> pageDoneTasks(Page<WfTaskVO> page, String keyword) {
        Long userId = SecurityUtils.getCurrentUserId();
        return queryApproverTasks(page, userId, List.of("APPROVED", "REJECTED", "RETURNED", "TRANSFERRED"), keyword);
    }

    @Override
    public IPage<WfCcRecordVO> pageCcRecords(Page<WfCcRecordVO> page, Integer isRead, String keyword) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<WfCcRecord> wrapper = new LambdaQueryWrapper<WfCcRecord>()
                .eq(WfCcRecord::getUserId, userId);
        if (isRead != null) {
            wrapper.eq(WfCcRecord::getIsRead, isRead);
        }
        wrapper.orderByDesc(WfCcRecord::getId);

        Page<WfCcRecord> rawPage = wfCcRecordMapper.selectPage(new Page<>(page.getCurrent(), page.getSize()), wrapper);
        List<WfCcRecordVO> enriched = queryHelper.enrichCcRecords(rawPage.getRecords());
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim().toLowerCase();
            enriched = enriched.stream()
                    .filter(vo -> containsIgnoreCase(vo.getRequestTitle(), kw)
                            || containsIgnoreCase(vo.getRequestNo(), kw)
                            || containsIgnoreCase(vo.getNodeName(), kw))
                    .toList();
        }
        Page<WfCcRecordVO> result = new Page<>(rawPage.getCurrent(), rawPage.getSize(), rawPage.getTotal());
        result.setRecords(enriched);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markCcRead(Long ccId) {
        Long userId = SecurityUtils.getCurrentUserId();
        WfCcRecord cc = wfCcRecordMapper.selectById(ccId);
        if (cc == null || !Objects.equals(cc.getUserId(), userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "抄送记录不存在");
        }
        if (Integer.valueOf(0).equals(cc.getIsRead())) {
            cc.setIsRead(1);
            cc.setReadTime(LocalDateTime.now());
            wfCcRecordMapper.updateById(cc);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveTask(Long taskId, WfTaskHandleDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        WfTask task = requirePendingApproverTask(taskId, userId);
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());
        FlowNode root = loadRootTree(instance.getVersionId());

        String comment = dto != null && StringUtils.hasText(dto.getComment()) ? dto.getComment().trim() : "同意";
        transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "APPROVED", comment);
        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, userId, "APPROVE", "PENDING", "APPROVED", comment);

        // 若为加签子任务：先检查同 parentTaskId 是否全部完成；若父任务为 WAITING（前加签），重新唤醒父任务
        if (task.getParentTaskId() != null) {
            long unfinishedChildren = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                    .eq(WfTask::getParentTaskId, task.getParentTaskId())
                    .in(WfTask::getStatus, List.of("PENDING", "WAITING")));
            if (unfinishedChildren > 0) {
                return;
            }
            WfTask parent = wfTaskMapper.selectById(task.getParentTaskId());
            if (parent != null && "WAITING".equals(parent.getStatus())) {
                wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                        .eq(WfTask::getId, parent.getId())
                        .eq(WfTask::getStatus, "WAITING")
                        .set(WfTask::getStatus, "PENDING")
                        .setSql("version = version + 1"));
                transitionSupport.notifyUsers(List.of(parent.getAssigneeId()),
                        "前加签完成待您审批",
                        "工单【" + request.getTitle() + "】前加签人员已全部同意，请您继续审批。",
                        "todo", "/request/todo");
                return;
            }
        }

        String multiMode = StringUtils.hasText(task.getMultiMode()) ? task.getMultiMode().toUpperCase() : "OR";
        if ("OR".equals(multiMode)) {
            transitionSupport.cancelActiveTasks(instance.getId(), task.getId(), task.getNodeId());
            transitionSupport.advanceFromNode(instance, root, task.getNodeId(), request);
            return;
        }
        if ("AND".equals(multiMode)) {
            long remain = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                    .eq(WfTask::getInstanceId, instance.getId())
                    .eq(WfTask::getRoundNo, task.getRoundNo())
                    .eq(WfTask::getNodeId, task.getNodeId())
                    .in(WfTask::getStatus, List.of("PENDING", "WAITING")));
            if (remain == 0) {
                transitionSupport.advanceFromNode(instance, root, task.getNodeId(), request);
            }
            return;
        }
        if ("SEQ".equals(multiMode)) {
            WfTask nextSeq = wfTaskMapper.selectOne(new LambdaQueryWrapper<WfTask>()
                    .eq(WfTask::getInstanceId, instance.getId())
                    .eq(WfTask::getRoundNo, task.getRoundNo())
                    .eq(WfTask::getNodeId, task.getNodeId())
                    .eq(WfTask::getStatus, "WAITING")
                    .gt(WfTask::getSeqNo, task.getSeqNo())
                    .orderByAsc(WfTask::getSeqNo)
                    .last("LIMIT 1"));
            if (nextSeq != null) {
                wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                        .eq(WfTask::getId, nextSeq.getId())
                        .eq(WfTask::getStatus, "WAITING")
                        .set(WfTask::getStatus, "PENDING")
                        .setSql("version = version + 1"));
                transitionSupport.notifyUsers(List.of(nextSeq.getAssigneeId()),
                        "依次审批轮到您处理",
                        "工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 已轮到您审批。",
                        "todo", "/request/todo");
            } else {
                transitionSupport.advanceFromNode(instance, root, task.getNodeId(), request);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectTask(Long taskId, WfTaskHandleDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getComment())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "驳回时必须填写驳回意见");
        }
        Long userId = SecurityUtils.getCurrentUserId();
        WfTask task = requirePendingApproverTask(taskId, userId);
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());

        String comment = dto.getComment().trim();
        transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "REJECTED", comment);
        transitionSupport.cancelActiveTasks(instance.getId(), task.getId(), null);

        instance.setStatus("REJECTED");
        instance.setFinishTime(LocalDateTime.now());
        wfInstanceMapper.updateById(instance);
        transitionSupport.updateRequestStatus(request, "REJECTED");

        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, userId, "REJECT", "PENDING", "REJECTED", comment);
        transitionSupport.notifyUsers(List.of(request.getApplicantId()),
                "提数申请已被驳回",
                "您的提数申请【" + request.getTitle() + "】在节点【" + task.getNodeName() + "】被驳回，原因：" + comment,
                "notice", "/request/my");
    }

    @Override
    public List<WfReturnTargetVO> listReturnTargets(Long taskId) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "任务不存在");
        }
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        FlowNode root = loadRootTree(instance.getVersionId());
        Map<String, Object> formValues = transitionSupport.parseMap(instance.getFormSnapshotJson());

        // 1. 固定包含 START（退回发起人修改重提）
        List<WfReturnTargetVO> targets = new ArrayList<>();
        targets.add(new WfReturnTargetVO(FlowNode.TYPE_START, "发起人（退回修改重提）", FlowNode.TYPE_START,
                instance.getRoundNo(), null, null));

        // 2. 计算当前有效路径上位于当前节点之前的所有历史已通过节点（排除跳过支路与当前节点自身）
        List<FlowNode> activePath = WorkflowTreeUtils.simulatePath(root, formValues);
        List<String> upstreamNodeIds = new ArrayList<>();
        Map<String, FlowNode> upstreamNodes = new LinkedHashMap<>();
        for (FlowNode n : activePath) {
            if (task.getNodeId().equals(n.getNodeId())) {
                break;
            }
            if (FlowNode.TYPE_APPROVER.equalsIgnoreCase(n.getNodeType())
                    || FlowNode.TYPE_EXPORT.equalsIgnoreCase(n.getNodeType())) {
                upstreamNodeIds.add(n.getNodeId());
                upstreamNodes.put(n.getNodeId(), n);
            }
        }
        if (upstreamNodeIds.isEmpty()) {
            return targets;
        }

        List<WfTask> passedTasks = wfTaskMapper.selectList(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instance.getId())
                .in(WfTask::getNodeId, upstreamNodeIds)
                .in(WfTask::getStatus, List.of("APPROVED", "DONE"))
                .orderByDesc(WfTask::getHandleTime)
                .orderByDesc(WfTask::getId));

        Map<String, WfTask> latestByNode = new LinkedHashMap<>();
        for (WfTask pt : passedTasks) {
            latestByNode.putIfAbsent(pt.getNodeId(), pt);
        }
        Set<Long> handlerIds = latestByNode.values().stream()
                .map(WfTask::getAssigneeId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> handlerNames = queryHelper.loadUserNames(handlerIds);

        for (String nodeId : upstreamNodeIds) {
            WfTask latest = latestByNode.get(nodeId);
            if (latest == null) {
                continue;
            }
            FlowNode node = upstreamNodes.get(nodeId);
            targets.add(new WfReturnTargetVO(
                    nodeId,
                    node.getNodeName(),
                    node.getNodeType(),
                    latest.getRoundNo(),
                    latest.getAssigneeId() != null ? handlerNames.get(latest.getAssigneeId()) : null,
                    latest.getHandleTime()
            ));
        }
        return targets;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnTask(Long taskId, WfTaskReturnDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "任务不存在");
        }
        if (!"PENDING".equals(task.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前任务不可退回，状态：" + task.getStatus());
        }
        if (task.getAssigneeId() != null && !Objects.equals(task.getAssigneeId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "您不是该任务的当前处理人");
        }
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());
        FlowNode root = loadRootTree(instance.getVersionId());
        FlowNode currentNode = WorkflowTreeUtils.findNodeById(root, task.getNodeId());

        // 若为 EXPORT 节点，校验节点是否开启 allowReturn
        if (FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType())
                && currentNode != null && !currentNode.configBoolean("allowReturn", true)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前导出节点配置不允许退回");
        }

        // 校验 targetNodeId 必须在合法可退回列表中
        String targetNodeId = dto.getTargetNodeId().trim();
        List<WfReturnTargetVO> allowedTargets = listReturnTargets(taskId);
        boolean validTarget = allowedTargets.stream().anyMatch(t -> targetNodeId.equals(t.getNodeId()));
        if (!validTarget) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "目标退回节点无效或不在当前已通过路径中：" + targetNodeId);
        }

        String comment = dto.getComment().trim();
        transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "RETURNED", comment);
        // 若为导出节点退回，清理未完成的锁定 SQL 快照
        if (FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType())) {
            wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                    .eq(WfTask::getId, task.getId())
                    .set(WfTask::getLockedDsId, null)
                    .set(WfTask::getLockedSqlText, null)
                    .set(WfTask::getLockedExecLogId, null));
        }

        // 取消当前节点与实例上其余未完成任务，严禁删除任何历史记录
        transitionSupport.cancelActiveTasks(instance.getId(), task.getId(), null);

        int prevRound = instance.getRoundNo() == null ? 1 : instance.getRoundNo();
        int nextRound = prevRound + 1;
        instance.setRoundNo(nextRound);

        transitionSupport.writeActionLog(instance.getId(), prevRound, task.getId(),
                task.getNodeId(), targetNodeId, userId, "RETURN", "PENDING", "RETURNED", comment);

        if (FlowNode.TYPE_START.equalsIgnoreCase(targetNodeId)) {
            instance.setStatus("RETURNED");
            instance.setCurrentNodeId(FlowNode.TYPE_START);
            instance.setReturnResumeNodeId(null);
            wfInstanceMapper.updateById(instance);
            transitionSupport.updateRequestStatus(request, "RETURNED");

            transitionSupport.notifyUsers(List.of(request.getApplicantId()),
                    "提数申请已退回修改",
                    "您的提数申请【" + request.getTitle() + "】已被节点【" + task.getNodeName() + "】退回，请修改后重提。原因：" + comment,
                    "todo", "/request/my");
            return;
        }

        // 退回至历史已通过的 APPROVER / EXPORT 节点
        FlowNode targetNode = WorkflowTreeUtils.findNodeById(root, targetNodeId);
        if (targetNode == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退回目标节点不存在：" + targetNodeId);
        }
        String returnMode = currentNode != null
                ? currentNode.configString("returnMode", "REPLAY_PATH").toUpperCase()
                : "REPLAY_PATH";
        instance.setReturnResumeNodeId("RETURN_TO_CURRENT".equals(returnMode) ? task.getNodeId() : null);
        instance.setStatus("RUNNING");
        instance.setCurrentNodeId(targetNodeId);
        wfInstanceMapper.updateById(instance);

        Map<String, Object> formValues = transitionSupport.parseMap(instance.getFormSnapshotJson());
        Map<String, List<Long>> selectedAssignees = transitionSupport.parseSelectedAssignees(instance.getSelectedAssigneesJson());
        boolean stopped = transitionSupport.enterConcreteNode(instance, root, targetNode, request, formValues, selectedAssignees);
        if (!stopped) {
            transitionSupport.advanceFromNode(instance, root, targetNode.getNodeId(), request);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferTask(Long taskId, WfTaskTransferDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        WfTask task = requirePendingApproverTask(taskId, userId);
        doTransfer(task, userId, dto.getTargetUserId(), dto.getComment());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addSignTask(Long taskId, WfTaskAddSignDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        WfTask task = requirePendingApproverTask(taskId, userId);
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());

        List<Long> validTargets = assigneeResolver.filterActiveUserIds(dto.getTargetUserIds()).stream()
                .filter(id -> !Objects.equals(id, userId))
                .toList();
        if (validTargets.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "加签目标人员无效或仅包含本人");
        }
        String mode = StringUtils.hasText(dto.getMode()) ? dto.getMode().trim().toUpperCase() : "BEFORE";
        String comment = StringUtils.hasText(dto.getComment()) ? dto.getComment().trim() : ("BEFORE".equals(mode) ? "前加签" : "后加签");

        if ("BEFORE".equals(mode)) {
            transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "WAITING", comment);
        } else if ("AFTER".equals(mode)) {
            transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "APPROVED", comment);
        } else {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的加签方式：" + mode);
        }

        int seq = 1;
        for (Long targetUid : validTargets) {
            WfTask sub = new WfTask();
            sub.setInstanceId(task.getInstanceId());
            sub.setRoundNo(task.getRoundNo());
            sub.setNodeId(task.getNodeId());
            sub.setNodeName(task.getNodeName() + ("BEFORE".equals(mode) ? "（前加签）" : "（后加签）"));
            sub.setNodeType(FlowNode.TYPE_APPROVER);
            sub.setAssigneeId(targetUid);
            sub.setMultiMode("AND");
            sub.setSeqNo(seq++);
            sub.setParentTaskId(task.getId());
            sub.setFromUserId(userId);
            sub.setStatus("PENDING");
            wfTaskMapper.insert(sub);
        }

        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, userId, "ADD_SIGN", "PENDING",
                "BEFORE".equals(mode) ? "WAITING" : "APPROVED",
                ("BEFORE".equals(mode) ? "前加签：" : "后加签：") + comment);
        transitionSupport.notifyUsers(validTargets,
                "加签审批待办提醒",
                "您收到来自工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 的加签审批任务。",
                "todo", "/request/todo");
    }

    @Override
    public WfTimelineVO getTimeline(Long instanceId) {
        WfInstance instance = wfInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "流程实例不存在");
        }
        checkInstanceViewPermission(instance);
        return queryHelper.buildTimeline(instance);
    }

    @Override
    public WfTimelineVO getTimelineByRequestId(Long requestId) {
        WfInstance instance = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, requestId));
        if (instance == null) {
            return null;
        }
        return queryHelper.buildTimeline(instance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claimExportTask(Long taskId, Long operatorId) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null || !FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出任务不存在");
        }
        if (!"PENDING".equals(task.getStatus()) || task.getAssigneeId() != null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该导出任务已被他人认领或已完成");
        }
        // 校验角色候选资格（超管免检）
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        boolean isSuperAdmin = loginUser != null && loginUser.isSuperAdmin();
        if (!isSuperAdmin && StringUtils.hasText(task.getCandidateRoleIds())) {
            List<Long> candidateRoles = parseLongListJson(task.getCandidateRoleIds());
            if (!candidateRoles.isEmpty()) {
                Set<Long> myRoles = sysRoleMapper.selectActiveRolesByUserId(operatorId).stream()
                        .map(SysRole::getId).collect(Collectors.toSet());
                boolean match = candidateRoles.stream().anyMatch(myRoles::contains);
                if (!match) {
                    throw new BusinessException(ResultCode.FORBIDDEN, "您不在该导出任务的候选角色范围内");
                }
            }
        }

        int rows = wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                .eq(WfTask::getId, task.getId())
                .eq(WfTask::getNodeType, FlowNode.TYPE_EXPORT)
                .eq(WfTask::getStatus, "PENDING")
                .isNull(WfTask::getAssigneeId)
                .eq(WfTask::getVersion, task.getVersion())
                .set(WfTask::getAssigneeId, operatorId)
                .setSql("version = version + 1"));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "认领冲突：该导出任务刚刚被其他同事认领");
        }

        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest req = dataRequestMapper.selectById(instance.getRequestId());
        transitionSupport.updateRequestStatus(req, "EXPORTING");
        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, operatorId, "CLAIM", "WAIT_EXPORT", "EXPORTING", "认领导出任务");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseExportTask(Long taskId, Long operatorId, String comment) {
        WfTask task = requireOwnedPendingExportTask(taskId, operatorId);
        int rows = wfTaskMapper.update(null, new LambdaUpdateWrapper<WfTask>()
                .eq(WfTask::getId, task.getId())
                .eq(WfTask::getStatus, "PENDING")
                .eq(WfTask::getAssigneeId, operatorId)
                .eq(WfTask::getVersion, task.getVersion())
                .set(WfTask::getAssigneeId, null)
                .set(WfTask::getLockedDsId, null)
                .set(WfTask::getLockedSqlText, null)
                .set(WfTask::getLockedExecLogId, null)
                .setSql("version = version + 1"));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "释放失败：任务状态已变化，请刷新");
        }

        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest req = dataRequestMapper.selectById(instance.getRequestId());
        transitionSupport.updateRequestStatus(req, "WAIT_EXPORT");
        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, operatorId, "RELEASE", "EXPORTING", "WAIT_EXPORT",
                StringUtils.hasText(comment) ? comment.trim() : "释放任务回导出池");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferExportTask(Long taskId, Long operatorId, Long targetUserId, String comment) {
        WfTask task = requireOwnedPendingExportTask(taskId, operatorId);
        doTransfer(task, operatorId, targetUserId, comment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeExportTask(Long taskId, Long operatorId, String comment) {
        WfTask task = requireOwnedPendingExportTask(taskId, operatorId);
        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());
        FlowNode root = loadRootTree(instance.getVersionId());
        FlowNode exportNode = WorkflowTreeUtils.findNodeById(root, task.getNodeId());

        String releaseTiming = exportNode != null
                ? exportNode.configString("releaseTiming", "ON_NODE_COMPLETE").toUpperCase()
                : "ON_NODE_COMPLETE";

        String note = StringUtils.hasText(comment) ? comment.trim() : "已完成数据导出并交付";
        transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "DONE", note);

        // 根据 releaseTiming 设置本次导出记录的可见性状态
        List<DataExportRecord> taskRecords = dataExportRecordMapper.selectList(
                new LambdaQueryWrapper<DataExportRecord>()
                        .eq(DataExportRecord::getTaskId, task.getId())
                        .eq(DataExportRecord::getJobStatus, "SUCCESS"));
        LocalDateTime now = LocalDateTime.now();
        for (DataExportRecord rec : taskRecords) {
            if ("ON_NODE_COMPLETE".equals(releaseTiming)) {
                rec.setReleaseStatus("RELEASED");
                if (rec.getExpireTime() == null) {
                    rec.setExpireTime(now.plusDays(7));
                }
            } else {
                rec.setReleaseStatus("PENDING_REVIEW");
            }
            dataExportRecordMapper.updateById(rec);
        }

        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, operatorId, "COMPLETE_EXPORT", "PENDING", "DONE",
                note + ("ON_FLOW_END".equals(releaseTiming) ? "（文件暂置 PENDING_REVIEW，待后续复核通过后开放下载）" : ""));

        transitionSupport.advanceFromNode(instance, root, task.getNodeId(), request);
    }

    private void doTransfer(WfTask task, Long operatorId, Long targetUserId, String comment) {
        if (Objects.equals(operatorId, targetUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能将任务转交给自己");
        }
        SysUser targetUser = sysUserMapper.selectById(targetUserId);
        if (targetUser == null || !Integer.valueOf(1).equals(targetUser.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "目标处理人不存在或已停用");
        }

        WfInstance instance = requireRunningInstance(task.getInstanceId());
        DataRequest request = dataRequestMapper.selectById(instance.getRequestId());
        String note = StringUtils.hasText(comment) ? comment.trim() : "任务转交";

        transitionSupport.updateTaskStatusOptimistic(task, "PENDING", "TRANSFERRED", note);

        WfTask spawned = new WfTask();
        spawned.setInstanceId(task.getInstanceId());
        spawned.setRoundNo(task.getRoundNo());
        spawned.setNodeId(task.getNodeId());
        spawned.setNodeName(task.getNodeName());
        spawned.setNodeType(task.getNodeType());
        spawned.setAssigneeId(targetUserId);
        spawned.setCandidateRoleIds(task.getCandidateRoleIds());
        spawned.setMultiMode(task.getMultiMode());
        spawned.setSeqNo(task.getSeqNo());
        spawned.setParentTaskId(task.getParentTaskId());
        spawned.setFromUserId(operatorId);
        spawned.setStatus("PENDING");
        spawned.setDueTime(task.getDueTime());
        spawned.setLockedDsId(task.getLockedDsId());
        spawned.setLockedSqlText(task.getLockedSqlText());
        spawned.setLockedExecLogId(task.getLockedExecLogId());
        wfTaskMapper.insert(spawned);

        transitionSupport.writeActionLog(instance.getId(), task.getRoundNo(), task.getId(),
                task.getNodeId(), null, operatorId, "TRANSFER", "PENDING", "TRANSFERRED",
                "转交给 " + (StringUtils.hasText(targetUser.getRealName()) ? targetUser.getRealName() : targetUser.getUsername())
                        + "：" + note);
        transitionSupport.notifyUsers(List.of(targetUserId),
                "收到转交任务提醒",
                "工单【" + request.getTitle() + "】(" + request.getRequestNo() + ") 在节点【" + task.getNodeName() + "】已转交由您处理。",
                "todo", FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType()) ? "/export/tasks" : "/request/todo");
    }

    private IPage<WfTaskVO> queryApproverTasks(Page<WfTaskVO> page, Long userId, List<String> statuses, String keyword) {
        LambdaQueryWrapper<WfTask> wrapper = new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getNodeType, FlowNode.TYPE_APPROVER)
                .eq(WfTask::getAssigneeId, userId)
                .in(WfTask::getStatus, statuses)
                .orderByDesc(WfTask::getId);

        Page<WfTask> rawPage = wfTaskMapper.selectPage(new Page<>(page.getCurrent(), page.getSize()), wrapper);
        List<WfTaskVO> enriched = queryHelper.enrichTasks(rawPage.getRecords());
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim().toLowerCase();
            enriched = enriched.stream()
                    .filter(vo -> containsIgnoreCase(vo.getRequestTitle(), kw)
                            || containsIgnoreCase(vo.getRequestNo(), kw)
                            || containsIgnoreCase(vo.getNodeName(), kw)
                            || containsIgnoreCase(vo.getApplicantName(), kw))
                    .toList();
        }
        Page<WfTaskVO> result = new Page<>(rawPage.getCurrent(), rawPage.getSize(), rawPage.getTotal());
        result.setRecords(enriched);
        return result;
    }

    private WfTask requirePendingApproverTask(Long taskId, Long userId) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null || !FlowNode.TYPE_APPROVER.equalsIgnoreCase(task.getNodeType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "审批任务不存在");
        }
        if (!"PENDING".equals(task.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该审批任务已处理，当前状态：" + task.getStatus());
        }
        if (!Objects.equals(task.getAssigneeId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权处理他人的审批任务");
        }
        return task;
    }

    private WfTask requireOwnedPendingExportTask(Long taskId, Long operatorId) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null || !FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出任务不存在");
        }
        if (!"PENDING".equals(task.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "导出任务已非待处理状态：" + task.getStatus());
        }
        if (!Objects.equals(task.getAssigneeId(), operatorId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "请先认领该导出任务或确认任务归属");
        }
        return task;
    }

    private WfInstance requireRunningInstance(Long instanceId) {
        WfInstance inst = wfInstanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "审批流实例不存在");
        }
        if (!"RUNNING".equals(inst.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "流程实例非运行状态：" + inst.getStatus());
        }
        return inst;
    }

    private FlowNode loadRootTree(Long versionId) {
        WfVersion ver = wfVersionMapper.selectById(versionId);
        if (ver == null || !StringUtils.hasText(ver.getFlowJson())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到关联的流程版本快照");
        }
        return WorkflowTreeUtils.parse(ver.getFlowJson(), objectMapper);
    }

    private void checkInstanceViewPermission(WfInstance instance) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        if (loginUser.isSuperAdmin()) {
            return;
        }
        if (Objects.equals(instance.getStarterId(), loginUser.getUserId())) {
            return;
        }
        DataScopeService.DataScope scope = dataScopeService.resolve(loginUser);
        if (scope.canAccess(instance.getStarterId(), instance.getStarterDeptId())) {
            return;
        }
        long taskParticipated = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getAssigneeId, loginUser.getUserId()));
        if (taskParticipated > 0) {
            return;
        }
        long ccParticipated = wfCcRecordMapper.selectCount(new LambdaQueryWrapper<WfCcRecord>()
                .eq(WfCcRecord::getInstanceId, instance.getId())
                .eq(WfCcRecord::getUserId, loginUser.getUserId()));
        if (ccParticipated > 0) {
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该审批实例时间线");
    }

    private String extractJsonText(JsonNode node) {
        if (node.isTextual()) {
            return node.asText();
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "flowJson 解析失败");
        }
    }

    private List<Long> parseLongListJson(String json) {
        try {
            List<?> raw = objectMapper.readValue(json, List.class);
            return FlowNode.extractLongList(raw);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private boolean containsIgnoreCase(String text, String kw) {
        return text != null && text.toLowerCase().contains(kw);
    }
}
