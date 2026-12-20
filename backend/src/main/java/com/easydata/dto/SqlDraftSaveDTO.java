package com.easydata.dto;

import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * SQL 工作台多 Tab 草稿保存入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlDraftSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 草稿ID（新增为空，更新传入） */
    private Long id;

    /** 关联 EXPORT 任务ID（自由探查为空） */
    private Long taskId;

    /** 标签标题 */
    @Size(max = 128, message = "标签标题不能超过 128 个字符")
    private String title;

    /** 当前选中数据源ID */
    private Long datasourceId;

    /** SQL 草稿正文 */
    private String sqlText;

    /** 标签排序号 */
    private Integer sortNo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }
}
