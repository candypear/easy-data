package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.SqlCancelDTO;
import com.easydata.dto.SqlDraftSaveDTO;
import com.easydata.dto.SqlExecuteDTO;
import com.easydata.dto.SqlLockPipelineDTO;
import com.easydata.service.SqlWorkbenchService;
import com.easydata.vo.SqlDraftVO;
import com.easydata.vo.SqlExecLogVO;
import com.easydata.vo.SqlExecuteResultVO;
import com.easydata.vo.SqlLockResultVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * SQL 工作台只读查询、取消、历史、草稿与 Pipeline 锁定接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/sql-workbench")
public class SqlWorkbenchController {

    private final SqlWorkbenchService sqlWorkbenchService;

    public SqlWorkbenchController(SqlWorkbenchService sqlWorkbenchService) {
        this.sqlWorkbenchService = sqlWorkbenchService;
    }

    /**
     * 提交只读 SQL 预览查询
     *
     * @param dto 查询执行入参
     * @return 在线预览结果（≤ 1000 行）
     */
    @PostMapping("/execute")
    @PreAuthorize("@perm.has('workbench:sql:execute')")
    public Result<SqlExecuteResultVO> execute(@RequestBody @Validated SqlExecuteDTO dto) {
        return Result.success(sqlWorkbenchService.executePreview(dto));
    }

    /**
     * 提交后台异步只读查询，立即返回 queryId，由独立后台线程池执行
     */
    @PostMapping("/execute-async")
    @PreAuthorize("@perm.has('workbench:sql:execute')")
    public Result<SqlExecuteResultVO> executeAsync(@RequestBody @Validated SqlExecuteDTO dto) {
        return Result.success(sqlWorkbenchService.submitAsyncQuery(dto));
    }

    /**
     * 轮询后台异步查询状态与结果
     */
    @GetMapping("/execute-async/{queryId}")
    @PreAuthorize("@perm.has('workbench:sql:execute')")
    public Result<SqlExecuteResultVO> getAsyncResult(@PathVariable String queryId) {
        return Result.success(sqlWorkbenchService.getAsyncQueryStatus(queryId));
    }

    /**
     * 主动中止正在执行的查询
     *
     * @param dto 取消入参
     * @return 是否成功下发取消信号
     */
    @PostMapping("/cancel")
    @PreAuthorize("@perm.has('workbench:sql:cancel')")
    public Result<Map<String, Boolean>> cancel(@RequestBody @Validated SqlCancelDTO dto) {
        return Result.success(Map.of("canceled", sqlWorkbenchService.cancelQuery(dto)));
    }

    /**
     * 分页查询 SQL 执行与只读拦截历史
     *
     * @param page         分页参数（current、size）
     * @param taskId       可选关联导出任务ID
     * @param datasourceId 可选数据源ID
     * @return 执行历史分页结果
     */
    @GetMapping("/history")
    @PreAuthorize("@perm.has('workbench:sql:access')")
    public Result<IPage<SqlExecLogVO>> pageHistory(
            Page<SqlExecLogVO> page,
            @RequestParam(value = "taskId", required = false) Long taskId,
            @RequestParam(value = "datasourceId", required = false) Long datasourceId) {
        return Result.success(sqlWorkbenchService.pageHistory(page, taskId, datasourceId));
    }

    /**
     * 获取当前用户的多 Tab 草稿列表
     *
     * @param taskId 可选关联 EXPORT 任务ID
     * @return 草稿列表
     */
    @GetMapping("/drafts")
    @PreAuthorize("@perm.has('workbench:sql:access')")
    public Result<List<SqlDraftVO>> listDrafts(
            @RequestParam(value = "taskId", required = false) Long taskId) {
        return Result.success(sqlWorkbenchService.listDrafts(taskId));
    }

    /**
     * 新增或更新工作台 Tab 草稿
     *
     * @param dto 草稿入参
     * @return 保存后的草稿
     */
    @PostMapping("/drafts")
    @PreAuthorize("@perm.has('workbench:sql:access')")
    public Result<SqlDraftVO> saveDraft(@RequestBody @Validated SqlDraftSaveDTO dto) {
        return Result.success(sqlWorkbenchService.saveDraft(dto));
    }

    /**
     * 关闭并删除指定 Tab 草稿
     *
     * @param id 草稿ID
     * @return 操作结果
     */
    @DeleteMapping("/drafts/{id}")
    @PreAuthorize("@perm.has('workbench:sql:access')")
    public Result<Void> removeDraft(@PathVariable Long id) {
        sqlWorkbenchService.removeDraft(id);
        return Result.success();
    }

    /**
     * 将验证通过的 SQL 锁定为已认领 EXPORT 任务的待加工快照（自由探查 EXPLORE 模式禁调）
     *
     * @param dto 锁定入参
     * @return 锁定结果
     */
    @PostMapping("/lock-for-pipeline")
    @PreAuthorize("@perm.has('export:task:execute')")
    public Result<SqlLockResultVO> lockForPipeline(@RequestBody @Validated SqlLockPipelineDTO dto) {
        return Result.success(sqlWorkbenchService.lockForPipeline(dto));
    }
}
