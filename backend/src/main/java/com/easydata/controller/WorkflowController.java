package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.WfDefinitionCreateDTO;
import com.easydata.dto.WfDraftSaveDTO;
import com.easydata.dto.WfPreviewNodesDTO;
import com.easydata.dto.WfStatusDTO;
import com.easydata.dto.WfTaskAddSignDTO;
import com.easydata.dto.WfTaskHandleDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.entity.WfDefinition;
import com.easydata.service.WfDefinitionService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.WfCcRecordVO;
import com.easydata.vo.WfDefinitionVO;
import com.easydata.vo.WfPreviewNodeVO;
import com.easydata.vo.WfReturnTargetVO;
import com.easydata.vo.WfTaskVO;
import com.easydata.vo.WfTimelineVO;
import com.easydata.vo.WfValidateResultVO;
import com.easydata.vo.WfVersionVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 自研节点树审批流引擎接口：流程定义 4 步设计器、提单路径预览与运行时审批操作
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WfDefinitionService wfDefinitionService;
    private final WorkflowEngineService workflowEngineService;

    public WorkflowController(WfDefinitionService wfDefinitionService,
                              WorkflowEngineService workflowEngineService) {
        this.wfDefinitionService = wfDefinitionService;
        this.workflowEngineService = workflowEngineService;
    }

    // ==================== 6.1 流程定义与 4 步设计器 ====================

    /**
     * 管理端分页查询流程定义列表
     */
    @GetMapping("/definitions")
    @PreAuthorize("@perm.has('workflow:def:list')")
    public Result<IPage<WfDefinitionVO>> pageDefinitions(
            Page<WfDefinition> page,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "groupName", required = false) String groupName,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(wfDefinitionService.pageDefinitions(page, keyword, groupName, status));
    }

    /**
     * 发起端：获取当前用户有权限发起的已发布流程卡片列表
     */
    @GetMapping("/definitions/available")
    public Result<List<WfDefinitionVO>> listAvailable() {
        return Result.success(wfDefinitionService.listAvailableDefinitions());
    }

    /**
     * 获取流程定义详情及最新草稿/发布版本 4 步 JSON
     */
    @GetMapping("/definitions/{id}")
    @PreAuthorize("@perm.has('workflow:def:list')")
    public Result<WfDefinitionVO> getDefinition(@PathVariable Long id) {
        return Result.success(wfDefinitionService.getDefinitionDetail(id));
    }

    /**
     * 新建流程定义（同时初始化 v1 草稿）
     */
    @PostMapping("/definitions")
    @PreAuthorize("@perm.has('workflow:def:add')")
    public Result<WfDefinitionVO> createDefinition(@Valid @RequestBody WfDefinitionCreateDTO dto) {
        return Result.success(wfDefinitionService.createDefinition(dto));
    }

    /**
     * 保存 4 步草稿（允许暂不完整）
     */
    @PutMapping("/definitions/{id}/draft")
    @PreAuthorize("@perm.has('workflow:def:edit')")
    public Result<WfDefinitionVO> saveDraft(@PathVariable Long id, @Valid @RequestBody WfDraftSaveDTO dto) {
        return Result.success(wfDefinitionService.saveDraft(id, dto));
    }

    /**
     * 发布前静态合法性校验
     */
    @PostMapping("/definitions/{id}/validate")
    @PreAuthorize("@perm.has('workflow:def:edit')")
    public Result<WfValidateResultVO> validate(@PathVariable Long id) {
        return Result.success(wfDefinitionService.validateDefinition(id));
    }

    /**
     * 校验通过后发布新版本快照（不改变在途工单版本）
     */
    @PostMapping("/definitions/{id}/publish")
    @PreAuthorize("@perm.has('workflow:def:publish')")
    public Result<WfVersionVO> publish(@PathVariable Long id) {
        return Result.success(wfDefinitionService.publishDefinition(id));
    }

    /**
     * 复制流程快速创建新定义
     */
    @PostMapping("/definitions/{id}/copy")
    @PreAuthorize("@perm.has('workflow:def:add')")
    public Result<WfDefinitionVO> copy(@PathVariable Long id) {
        return Result.success(wfDefinitionService.copyDefinition(id));
    }

    /**
     * 启用 / 停用流程
     */
    @PutMapping("/definitions/{id}/status")
    @PreAuthorize("@perm.has('workflow:def:edit')")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody WfStatusDTO dto) {
        wfDefinitionService.updateStatus(id, dto.getStatus());
        return Result.success();
    }

    /**
     * 逻辑删除流程定义
     */
    @DeleteMapping("/definitions/{id}")
    @PreAuthorize("@perm.has('workflow:def:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        wfDefinitionService.removeDefinition(id);
        return Result.success();
    }

    /**
     * 查看历史版本列表
     */
    @GetMapping("/definitions/{id}/versions")
    @PreAuthorize("@perm.has('workflow:def:list')")
    public Result<List<WfVersionVO>> listVersions(@PathVariable Long id) {
        return Result.success(wfDefinitionService.listVersions(id));
    }

    // ==================== 6.2 提单预览与运行时审批 ====================

    /**
     * 传入 definitionId + 表单草稿，演算命中路径并标记 INITIATOR_SELECT 节点与候选人
     */
    @PostMapping("/preview-nodes")
    public Result<List<WfPreviewNodeVO>> previewNodes(@RequestBody WfPreviewNodesDTO dto) {
        return Result.success(workflowEngineService.previewNodes(dto));
    }

    /**
     * 「待我审批」分页列表
     */
    @GetMapping("/tasks/todo")
    @PreAuthorize("@perm.has('workflow:task:approve')")
    public Result<IPage<WfTaskVO>> todo(Page<WfTaskVO> page,
                                        @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(workflowEngineService.pageTodoTasks(page, keyword));
    }

    /**
     * 「我已审批」分页列表
     */
    @GetMapping("/tasks/done")
    @PreAuthorize("@perm.has('workflow:task:approve')")
    public Result<IPage<WfTaskVO>> done(Page<WfTaskVO> page,
                                        @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(workflowEngineService.pageDoneTasks(page, keyword));
    }

    /**
     * 「抄送我的」分页列表
     */
    @GetMapping("/tasks/cc")
    public Result<IPage<WfCcRecordVO>> cc(Page<WfCcRecordVO> page,
                                          @RequestParam(value = "isRead", required = false) Integer isRead,
                                          @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(workflowEngineService.pageCcRecords(page, isRead, keyword));
    }

    /**
     * 标记抄送已读
     */
    @PostMapping("/tasks/cc/{ccId}/read")
    public Result<Void> readCc(@PathVariable Long ccId) {
        workflowEngineService.markCcRead(ccId);
        return Result.success();
    }

    /**
     * 同意审批
     */
    @PostMapping("/tasks/{taskId}/approve")
    @PreAuthorize("@perm.has('workflow:task:approve')")
    public Result<Void> approve(@PathVariable Long taskId, @Valid @RequestBody(required = false) WfTaskHandleDTO dto) {
        workflowEngineService.approveTask(taskId, dto);
        return Result.success();
    }

    /**
     * 驳回（意见必填）
     */
    @PostMapping("/tasks/{taskId}/reject")
    @PreAuthorize("@perm.has('workflow:task:approve')")
    public Result<Void> reject(@PathVariable Long taskId, @Valid @RequestBody WfTaskHandleDTO dto) {
        workflowEngineService.rejectTask(taskId, dto);
        return Result.success();
    }

    /**
     * 查询可退回目标列表
     */
    @GetMapping("/tasks/{taskId}/return-targets")
    @PreAuthorize("@perm.has('workflow:task:return') or @perm.has('export:task:deliver')")
    public Result<List<WfReturnTargetVO>> returnTargets(@PathVariable Long taskId) {
        return Result.success(workflowEngineService.listReturnTargets(taskId));
    }

    /**
     * 退回至 START 或任意历史已通过节点
     */
    @PostMapping("/tasks/{taskId}/return")
    @PreAuthorize("@perm.has('workflow:task:return')")
    public Result<Void> returnTask(@PathVariable Long taskId, @Valid @RequestBody WfTaskReturnDTO dto) {
        workflowEngineService.returnTask(taskId, dto);
        return Result.success();
    }

    /**
     * 转交审批任务
     */
    @PostMapping("/tasks/{taskId}/transfer")
    @PreAuthorize("@perm.has('workflow:task:transfer')")
    public Result<Void> transfer(@PathVariable Long taskId, @Valid @RequestBody WfTaskTransferDTO dto) {
        workflowEngineService.transferTask(taskId, dto);
        return Result.success();
    }

    /**
     * 加签（前加签 / 后加签）
     */
    @PostMapping("/tasks/{taskId}/add-sign")
    @PreAuthorize("@perm.has('workflow:task:addsign')")
    public Result<Void> addSign(@PathVariable Long taskId, @Valid @RequestBody WfTaskAddSignDTO dto) {
        workflowEngineService.addSignTask(taskId, dto);
        return Result.success();
    }

    /**
     * 查询实例完整多轮次审批/导出时间线
     */
    @GetMapping("/instances/{instanceId}/timeline")
    public Result<WfTimelineVO> timeline(@PathVariable Long instanceId) {
        return Result.success(workflowEngineService.getTimeline(instanceId));
    }
}
