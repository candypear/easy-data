package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 元数据表索引缓存实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_table_meta")
public class DsTableMeta extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** Schema/命名空间 */
    @TableField("schema_name")
    private String schemaName;

    /** 表或视图名 */
    @TableField("table_name")
    private String tableName;

    /** 类型：TABLE/VIEW */
    @TableField("table_type")
    private String tableType;

    /** 表注释/描述 */
    @TableField("table_comment")
    private String tableComment;

    /** 字段是否已缓存：0-否 1-是 */
    @TableField("cols_synced")
    private Integer colsSynced;

    /** 字段最近抓取时间 */
    @TableField("cols_sync_time")
    private LocalDateTime colsSyncTime;

    /** 同步批次号 */
    @TableField("sync_batch_id")
    private String syncBatchId;

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public String getSchemaName() {
        return schemaName;
    }

    public void setSchemaName(String schemaName) {
        this.schemaName = schemaName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTableType() {
        return tableType;
    }

    public void setTableType(String tableType) {
        this.tableType = tableType;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }

    public Integer getColsSynced() {
        return colsSynced;
    }

    public void setColsSynced(Integer colsSynced) {
        this.colsSynced = colsSynced;
    }

    public LocalDateTime getColsSyncTime() {
        return colsSyncTime;
    }

    public void setColsSyncTime(LocalDateTime colsSyncTime) {
        this.colsSyncTime = colsSyncTime;
    }

    public String getSyncBatchId() {
        return syncBatchId;
    }

    public void setSyncBatchId(String syncBatchId) {
        this.syncBatchId = syncBatchId;
    }

    @Override
    public String toString() {
        return "DsTableMeta{" +
                "id=" + getId() +
                ", datasourceId=" + datasourceId +
                ", schemaName='" + schemaName + '\'' +
                ", tableName='" + tableName + '\'' +
                ", tableType='" + tableType + '\'' +
                ", colsSynced=" + colsSynced +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
