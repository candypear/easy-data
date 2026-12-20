package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.entity.SysRole;
import com.easydata.entity.WfTask;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.ExportTaskService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.WfTaskVO;
import com.easydata.workflow.FlowNode;
import com.easydata.workflow.WorkflowQueryHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 导出任务池服务实现（认领池 / 我处理中 / 已完成，核心流转委托审批流引擎保证事务与乐观锁一致）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class ExportTaskServiceImpl implements ExportTaskService {

    private final WfTaskMapper wfTaskMapper;
    private final SysRoleMapper sysRoleMapper;
    private final WorkflowQueryHelper queryHelper;
    private final WorkflowEngineService workflowEngineService;
    private final ObjectMapper objectMapper;

    public ExportTaskServiceImpl(WfTaskMapper wfTaskMapper,
                                 SysRoleMapper sysRoleMapper,
                                 WorkflowQueryHelper queryHelper,
                                 WorkflowEngineService workflowEngineService,
                                 ObjectMapper objectMapper) {
        this.wfTaskMapper = wfTaskMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.queryHelper = queryHelper;
        this.workflowEngineService = workflowEngineService;
        this.objectMapper = objectMapper;
    }

    @Override
    public IPage<WfTaskVO> pageExportTasks(Page<WfTaskVO> page, String tab, String keyword) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String mode = StringUtils.hasText(tab) ? tab.trim().toLowerCase() : "pool";

        LambdaQueryWrapper<WfTask> wrapper = new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getNodeType, FlowNode.TYPE_EXPORT);

        switch (mode) {
            case "mine" -> wrapper.eq(WfTask::getStatus, "PENDING")
                    .eq(WfTask::getAssigneeId, loginUser.getUserId());
            case "done" -> {
                wrapper.in(WfTask::getStatus, List.of("DONE", "RETURNED", "TRANSFERRED"));
                if (!loginUser.isSuperAdmin()) {
                    wrapper.eq(WfTask::getAssigneeId, loginUser.getUserId());
                }
            }
            default -> wrapper.eq(WfTask::getStatus, "PENDING")
                    .isNull(WfTask::getAssigneeId);
        }
        wrapper.orderByDesc(WfTask::getId);

        List<WfTask> rawList = wfTaskMapper.selectList(wrapper);

        // pool 模式按候选角色过滤（超管可见全部认领池任务）
        if ("pool".equals(mode) && !loginUser.isSuperAdmin() && !rawList.isEmpty()) {
            Set<Long> myRoleIds = sysRoleMapper.selectActiveRolesByUserId(loginUser.getUserId()).stream()
                    .map(SysRole::getId).collect(Collectors.toSet());
            rawList = rawList.stream()
                    .filter(t -> isEligibleForPool(t.getCandidateRoleIds(), myRoleIds))
                    .toList();
        }

        List<WfTaskVO> enriched = queryHelper.enrichTasks(rawList);
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim().toLowerCase();
            enriched = enriched.stream()
                    .filter(vo -> containsIgnoreCase(vo.getRequestTitle(), kw)
                            || containsIgnoreCase(vo.getRequestNo(), kw)
                            || containsIgnoreCase(vo.getNodeName(), kw)
                            || containsIgnoreCase(vo.getApplicantName(), kw))
                    .toList();
        }

        long current = Math.max(1, page.getCurrent());
        long size = Math.max(1, page.getSize());
        int total = enriched.size();
        int fromIdx = (int) Math.min((current - 1) * size, total);
        int toIdx = (int) Math.min(fromIdx + size, total);

        Page<WfTaskVO> result = new Page<>(current, size, total);
        result.setRecords(enriched.subList(fromIdx, toIdx));
        return result;
    }

    @Override
    public void claim(Long taskId) {
        workflowEngineService.claimExportTask(taskId, SecurityUtils.getCurrentUserId());
    }

    @Override
    public void release(Long taskId, DataRequestActionDTO dto) {
        workflowEngineService.releaseExportTask(taskId, SecurityUtils.getCurrentUserId(),
                dto != null ? dto.getComment() : null);
    }

    @Override
    public void transfer(Long taskId, WfTaskTransferDTO dto) {
        workflowEngineService.transferExportTask(taskId, SecurityUtils.getCurrentUserId(),
                dto.getTargetUserId(), dto.getComment());
    }

    @Override
    public void complete(Long taskId, DataRequestActionDTO dto) {
        workflowEngineService.completeExportTask(taskId, SecurityUtils.getCurrentUserId(),
                dto != null ? dto.getComment() : null);
    }

    @Override
    public void returnTask(Long taskId, WfTaskReturnDTO dto) {
        workflowEngineService.returnTask(taskId, dto);
    }

    private boolean isEligibleForPool(String candidateRoleIdsJson, Set<Long> myRoleIds) {
        if (!StringUtils.hasText(candidateRoleIdsJson)) {
            return true;
        }
        try {
            List<?> raw = objectMapper.readValue(candidateRoleIdsJson, List.class);
            List<Long> requiredRoles = FlowNode.extractLongList(raw);
            if (requiredRoles.isEmpty()) {
                return true;
            }
            return requiredRoles.stream().anyMatch(myRoleIds::contains);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean containsIgnoreCase(String text, String kw) {
        return text != null && text.toLowerCase().contains(kw);
    }
}
