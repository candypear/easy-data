package com.easydata.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.entity.DataRequest;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfActionLog;
import com.easydata.entity.WfCcRecord;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.entity.WfVersion;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfActionLogMapper;
import com.easydata.mapper.WfDefinitionMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.mapper.WfVersionMapper;
import com.easydata.vo.WfCcRecordVO;
import com.easydata.vo.WfTaskVO;
import com.easydata.vo.WfTimelineVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 审批任务、抄送记录与时间线视图组装助手
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class WorkflowQueryHelper {

    private final WfInstanceMapper wfInstanceMapper;
    private final WfDefinitionMapper wfDefinitionMapper;
    private final WfVersionMapper wfVersionMapper;
    private final WfTaskMapper wfTaskMapper;
    private final WfActionLogMapper wfActionLogMapper;
    private final DataRequestMapper dataRequestMapper;
    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;
    private final ObjectMapper objectMapper;

    public WorkflowQueryHelper(WfInstanceMapper wfInstanceMapper,
                               WfDefinitionMapper wfDefinitionMapper,
                               WfVersionMapper wfVersionMapper,
                               WfTaskMapper wfTaskMapper,
                               WfActionLogMapper wfActionLogMapper,
                               DataRequestMapper dataRequestMapper,
                               SysUserMapper sysUserMapper,
                               SysDeptMapper sysDeptMapper,
                               ObjectMapper objectMapper) {
        this.wfInstanceMapper = wfInstanceMapper;
        this.wfDefinitionMapper = wfDefinitionMapper;
        this.wfVersionMapper = wfVersionMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.wfActionLogMapper = wfActionLogMapper;
        this.dataRequestMapper = dataRequestMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.objectMapper = objectMapper;
    }

    public List<WfTaskVO> enrichTasks(List<WfTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> instIds = tasks.stream().map(WfTask::getInstanceId).collect(Collectors.toSet());
        Map<Long, WfInstance> instMap = wfInstanceMapper.selectBatchIds(instIds).stream()
                .collect(Collectors.toMap(WfInstance::getId, x -> x));

        Set<Long> reqIds = instMap.values().stream().map(WfInstance::getRequestId).collect(Collectors.toSet());
        Map<Long, DataRequest> reqMap = reqIds.isEmpty() ? Collections.emptyMap()
                : dataRequestMapper.selectBatchIds(reqIds).stream()
                .collect(Collectors.toMap(DataRequest::getId, x -> x));

        Set<Long> defIds = instMap.values().stream().map(WfInstance::getDefinitionId).collect(Collectors.toSet());
        Map<Long, WfDefinition> defMap = defIds.isEmpty() ? Collections.emptyMap()
                : wfDefinitionMapper.selectBatchIds(defIds).stream()
                .collect(Collectors.toMap(WfDefinition::getId, x -> x));

        Set<Long> userIds = new HashSet<>();
        Set<Long> deptIds = new HashSet<>();
        for (WfTask t : tasks) {
            if (t.getAssigneeId() != null) {
                userIds.add(t.getAssigneeId());
            }
            if (t.getFromUserId() != null) {
                userIds.add(t.getFromUserId());
            }
        }
        for (DataRequest r : reqMap.values()) {
            if (r.getApplicantId() != null) {
                userIds.add(r.getApplicantId());
            }
            if (r.getDeptId() != null) {
                deptIds.add(r.getDeptId());
            }
        }
        Map<Long, String> userNames = loadUserNames(userIds);
        Map<Long, String> deptNames = loadDeptNames(deptIds);

        List<WfTaskVO> out = new ArrayList<>(tasks.size());
        for (WfTask t : tasks) {
            WfTaskVO vo = new WfTaskVO();
            vo.setId(t.getId());
            vo.setInstanceId(t.getInstanceId());
            vo.setRoundNo(t.getRoundNo());
            vo.setNodeId(t.getNodeId());
            vo.setNodeName(t.getNodeName());
            vo.setNodeType(t.getNodeType());
            vo.setAssigneeId(t.getAssigneeId());
            vo.setAssigneeName(t.getAssigneeId() != null ? userNames.get(t.getAssigneeId()) : null);
            vo.setCandidateRoleIds(t.getCandidateRoleIds());
            vo.setMultiMode(t.getMultiMode());
            vo.setSeqNo(t.getSeqNo());
            vo.setFromUserId(t.getFromUserId());
            vo.setFromUserName(t.getFromUserId() != null ? userNames.get(t.getFromUserId()) : null);
            vo.setStatus(t.getStatus());
            vo.setComment(t.getComment());
            vo.setHandleTime(t.getHandleTime());
            vo.setDueTime(t.getDueTime());
            vo.setLockedDsId(t.getLockedDsId());
            vo.setLockedSqlText(t.getLockedSqlText());
            vo.setAllowReturn(true);
            vo.setCreateTime(t.getCreateTime());

            WfInstance inst = instMap.get(t.getInstanceId());
            if (inst != null) {
                vo.setRequestId(inst.getRequestId());
                WfDefinition def = defMap.get(inst.getDefinitionId());
                if (def != null) {
                    vo.setDefinitionName(def.getName());
                }
                DataRequest req = reqMap.get(inst.getRequestId());
                if (req != null) {
                    vo.setRequestNo(req.getRequestNo());
                    vo.setRequestTitle(req.getTitle());
                    vo.setApplicantId(req.getApplicantId());
                    vo.setApplicantName(userNames.get(req.getApplicantId()));
                    vo.setDeptName(deptNames.get(req.getDeptId()));
                    vo.setPurposeType(req.getPurposeType());
                    vo.setSensitiveLevel(req.getSensitiveLevel());
                    vo.setDatasourceId(req.getDatasourceId());
                }
            }
            out.add(vo);
        }
        return out;
    }

    public List<WfCcRecordVO> enrichCcRecords(List<WfCcRecord> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> instIds = records.stream().map(WfCcRecord::getInstanceId).collect(Collectors.toSet());
        Map<Long, WfInstance> instMap = wfInstanceMapper.selectBatchIds(instIds).stream()
                .collect(Collectors.toMap(WfInstance::getId, x -> x));
        Set<Long> reqIds = instMap.values().stream().map(WfInstance::getRequestId).collect(Collectors.toSet());
        Map<Long, DataRequest> reqMap = reqIds.isEmpty() ? Collections.emptyMap()
                : dataRequestMapper.selectBatchIds(reqIds).stream()
                .collect(Collectors.toMap(DataRequest::getId, x -> x));
        Set<Long> defIds = instMap.values().stream().map(WfInstance::getDefinitionId).collect(Collectors.toSet());
        Map<Long, WfDefinition> defMap = defIds.isEmpty() ? Collections.emptyMap()
                : wfDefinitionMapper.selectBatchIds(defIds).stream()
                .collect(Collectors.toMap(WfDefinition::getId, x -> x));
        Set<Long> userIds = reqMap.values().stream().map(DataRequest::getApplicantId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(userIds);

        List<WfCcRecordVO> out = new ArrayList<>(records.size());
        for (WfCcRecord cc : records) {
            WfCcRecordVO vo = new WfCcRecordVO();
            vo.setId(cc.getId());
            vo.setInstanceId(cc.getInstanceId());
            vo.setRoundNo(cc.getRoundNo());
            vo.setNodeId(cc.getNodeId());
            vo.setNodeName(cc.getNodeName());
            vo.setUserId(cc.getUserId());
            vo.setIsRead(cc.getIsRead());
            vo.setReadTime(cc.getReadTime());
            vo.setCreateTime(cc.getCreateTime());
            WfInstance inst = instMap.get(cc.getInstanceId());
            if (inst != null) {
                vo.setRequestId(inst.getRequestId());
                WfDefinition def = defMap.get(inst.getDefinitionId());
                if (def != null) {
                    vo.setDefinitionName(def.getName());
                }
                DataRequest req = reqMap.get(inst.getRequestId());
                if (req != null) {
                    vo.setRequestNo(req.getRequestNo());
                    vo.setRequestTitle(req.getTitle());
                    vo.setApplicantName(userNames.get(req.getApplicantId()));
                }
            }
            out.add(vo);
        }
        return out;
    }

    public WfTimelineVO buildTimeline(WfInstance instance) {
        WfDefinition def = wfDefinitionMapper.selectById(instance.getDefinitionId());
        WfVersion ver = wfVersionMapper.selectById(instance.getVersionId());
        FlowNode root = (ver != null && StringUtils.hasText(ver.getFlowJson()))
                ? WorkflowTreeUtils.parse(ver.getFlowJson(), objectMapper) : null;

        WfTimelineVO vo = new WfTimelineVO();
        vo.setInstanceId(instance.getId());
        vo.setRequestId(instance.getRequestId());
        vo.setDefinitionId(instance.getDefinitionId());
        vo.setDefinitionName(def != null ? def.getName() : "");
        vo.setVersionNo(ver != null ? ver.getVersionNo() : null);
        vo.setCurrentNodeId(instance.getCurrentNodeId());
        vo.setCurrentNodeName(resolveNodeName(root, instance.getCurrentNodeId()));
        vo.setRoundNo(instance.getRoundNo());
        vo.setStatus(instance.getStatus());
        vo.setFinishTime(instance.getFinishTime());

        List<WfTask> active = wfTaskMapper.selectList(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getRoundNo, instance.getRoundNo())
                .in(WfTask::getStatus, List.of("PENDING", "WAITING"))
                .orderByAsc(WfTask::getSeqNo)
                .orderByAsc(WfTask::getId));
        vo.setActiveTasks(enrichTasks(active));

        List<WfActionLog> logs = wfActionLogMapper.selectList(new LambdaQueryWrapper<WfActionLog>()
                .eq(WfActionLog::getInstanceId, instance.getId())
                .orderByAsc(WfActionLog::getId));
        Set<Long> opIds = logs.stream().map(WfActionLog::getOperatorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(opIds);

        List<WfTimelineVO.TimelineLogItem> items = new ArrayList<>(logs.size());
        for (WfActionLog log : logs) {
            WfTimelineVO.TimelineLogItem item = new WfTimelineVO.TimelineLogItem();
            item.setId(log.getId());
            item.setRoundNo(log.getRoundNo());
            item.setTaskId(log.getTaskId());
            item.setNodeId(log.getNodeId());
            item.setNodeName(resolveNodeName(root, log.getNodeId()));
            item.setTargetNodeId(log.getTargetNodeId());
            item.setTargetNodeName(resolveNodeName(root, log.getTargetNodeId()));
            item.setOperatorId(log.getOperatorId());
            item.setOperatorName(log.getOperatorId() != null && log.getOperatorId() > 0
                    ? userNames.getOrDefault(log.getOperatorId(), "用户#" + log.getOperatorId())
                    : "系统自动");
            item.setAction(log.getAction());
            item.setFromStatus(log.getFromStatus());
            item.setToStatus(log.getToStatus());
            item.setComment(log.getComment());
            item.setCreateTime(log.getCreateTime());
            items.add(item);
        }
        vo.setLogs(items);
        return vo;
    }

    public String resolveNodeName(FlowNode root, String nodeId) {
        if (!StringUtils.hasText(nodeId)) {
            return null;
        }
        if ("START".equalsIgnoreCase(nodeId)) {
            return "发起人";
        }
        if ("END".equalsIgnoreCase(nodeId)) {
            return "流程结束";
        }
        if (root != null) {
            FlowNode found = WorkflowTreeUtils.findNodeById(root, nodeId);
            if (found != null && StringUtils.hasText(found.getNodeName())) {
                return found.getNodeName();
            }
        }
        return nodeId;
    }

    public Map<Long, String> loadUserNames(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> valid = ids.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (valid.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> map = new HashMap<>();
        for (SysUser u : sysUserMapper.selectBatchIds(valid)) {
            map.put(u.getId(), StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername());
        }
        return map;
    }

    private Map<Long, String> loadDeptNames(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> valid = ids.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (valid.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> map = new HashMap<>();
        for (SysDept d : sysDeptMapper.selectBatchIds(valid)) {
            map.put(d.getId(), d.getName());
        }
        return map;
    }
}
