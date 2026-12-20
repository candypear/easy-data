package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * SQL 工作台多 Tab 草稿实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sql_draft")
public class SqlDraft extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属用户ID */
    @TableField("user_id")
    private Long userId;

    /** 关联 EXPORT 任务ID（自由探查为空） */
    @TableField("task_id")
    private Long taskId;

    /** 标签标题 */
    @TableField("title")
    private String title;

    /** 当前选中数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** SQL 草稿正文 */
    @TableField("sql_text")
    private String sqlText;

    /** 标签排序号 */
    @TableField("sort_no")
    private Integer sortNo;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    @Override
    public String toString() {
        return "SqlDraft{" +
                "id=" + getId() +
                ", userId=" + userId +
                ", taskId=" + taskId +
                ", title='" + title + '\'' +
                ", datasourceId=" + datasourceId +
                ", sortNo=" + sortNo +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
