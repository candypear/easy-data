package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.SqlCancelDTO;
import com.easydata.dto.SqlDraftSaveDTO;
import com.easydata.dto.SqlExecuteDTO;
import com.easydata.dto.SqlLockPipelineDTO;
import com.easydata.vo.SqlDraftVO;
import com.easydata.vo.SqlExecLogVO;
import com.easydata.vo.SqlExecuteResultVO;
import com.easydata.vo.SqlLockResultVO;

import java.util.List;

/**
 * SQL 工作台只读查询、取消、历史、草稿与 Pipeline 锁定服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SqlWorkbenchService {

    /**
     * 执行只读 SQL 预览查询（纵深只读校验 + setMaxRows(1000) + 超时 watchdog + 独立写 sql_exec_log）
     *
     * @param dto 查询执行入参
     * @return 在线预览结果
     */
    SqlExecuteResultVO executePreview(SqlExecuteDTO dto);

    /**
     * 提交后台异步只读 SQL 查询（立即返回 queryId，不占用前台 HTTP 线程等待 JDBC 执行）
     *
     * @param dto 查询执行入参
     * @return 排队中的查询状态视图
     */
    SqlExecuteResultVO submitAsyncQuery(SqlExecuteDTO dto);

    /**
     * 查询后台异步执行状态与结果
     *
     * @param queryId 查询ID
     * @return 执行中或终态的查询结果视图
     */
    SqlExecuteResultVO getAsyncQueryStatus(String queryId);

    /**
     * 按 queryId 主动中止正在执行的 SQL
     *
     * @param dto 取消入参
     * @return 是否成功下发取消信号
     */
    boolean cancelQuery(SqlCancelDTO dto);

    /**
     * 分页查询 SQL 执行与拦截历史
     *
     * @param page         分页参数
     * @param taskId       可选导出任务ID
     * @param datasourceId 可选数据源ID
     * @return 执行历史分页结果
     */
    IPage<SqlExecLogVO> pageHistory(Page<SqlExecLogVO> page, Long taskId, Long datasourceId);

    /**
     * 获取当前用户的多 Tab 草稿列表
     *
     * @param taskId 可选关联 EXPORT 任务ID
     * @return 草稿列表
     */
    List<SqlDraftVO> listDrafts(Long taskId);

    /**
     * 新增或更新 Tab 草稿
     *
     * @param dto 草稿入参
     * @return 保存后的草稿视图
     */
    SqlDraftVO saveDraft(SqlDraftSaveDTO dto);

    /**
     * 删除当前用户的指定 Tab 草稿
     *
     * @param id 草稿ID
     */
    void removeDraft(Long id);

    /**
     * 将验证通过的 SQL 锁定为已认领 EXPORT 任务的待加工快照（EXPLORE 模式严禁调用）
     *
     * @param dto 锁定入参
     * @return 锁定结果
     */
    SqlLockResultVO lockForPipeline(SqlLockPipelineDTO dto);
}
