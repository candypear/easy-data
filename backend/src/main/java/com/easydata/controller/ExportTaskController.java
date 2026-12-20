package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.service.ExportTaskService;
import com.easydata.vo.WfTaskVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 导出任务池接口（待认领 / 我处理中 / 已完成 + 认领 / 释放 / 转派 / 交付 / 退回）
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/export-tasks")
public class ExportTaskController {

    private final ExportTaskService exportTaskService;

    public ExportTaskController(ExportTaskService exportTaskService) {
        this.exportTaskService = exportTaskService;
    }

    /**
     * 分页查询导出任务列表（tab: pool-待认领 / mine-我处理中 / done-已完成）
     */
    @GetMapping
    @PreAuthorize("@perm.has('export:task:list')")
    public Result<IPage<WfTaskVO>> page(
            Page<WfTaskVO> page,
            @RequestParam(value = "tab", defaultValue = "pool") String tab,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(exportTaskService.pageExportTasks(page, tab, keyword));
    }

    /**
     * 乐观锁抢占认领导出任务
     */
    @PostMapping("/{taskId}/claim")
    @PreAuthorize("@perm.has('export:task:claim')")
    public Result<Void> claim(@PathVariable Long taskId) {
        exportTaskService.claim(taskId);
        return Result.success();
    }

    /**
     * 释放已认领导出任务回任务池
     */
    @PostMapping("/{taskId}/release")
    @PreAuthorize("@perm.has('export:task:release')")
    public Result<Void> release(@PathVariable Long taskId,
                                @Valid @RequestBody(required = false) DataRequestActionDTO dto) {
        exportTaskService.release(taskId, dto);
        return Result.success();
    }

    /**
     * 转派导出任务给其他导出人
     */
    @PostMapping("/{taskId}/transfer")
    @PreAuthorize("@perm.has('export:task:transfer')")
    public Result<Void> transfer(@PathVariable Long taskId, @Valid @RequestBody WfTaskTransferDTO dto) {
        exportTaskService.transfer(taskId, dto);
        return Result.success();
    }

    /**
     * 完成导出交付并推进流程（遵循 ON_NODE_COMPLETE / ON_FLOW_END）
     */
    @PostMapping("/{taskId}/complete")
    @PreAuthorize("@perm.has('export:task:deliver')")
    public Result<Void> complete(@PathVariable Long taskId,
                                 @Valid @RequestBody(required = false) DataRequestActionDTO dto) {
        exportTaskService.complete(taskId, dto);
        return Result.success();
    }

    /**
     * 导出人退回至发起人或上游已通过节点
     */
    @PostMapping("/{taskId}/return")
    @PreAuthorize("@perm.has('workflow:task:return') or @perm.has('export:task:deliver')")
    public Result<Void> returnTask(@PathVariable Long taskId, @Valid @RequestBody WfTaskReturnDTO dto) {
        exportTaskService.returnTask(taskId, dto);
        return Result.success();
    }
}
