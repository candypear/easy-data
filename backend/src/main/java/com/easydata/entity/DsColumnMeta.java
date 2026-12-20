package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 元数据字段缓存实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_column_meta")
public class DsColumnMeta extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属表索引ID */
    @TableField("table_meta_id")
    private Long tableMetaId;

    /** 数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** 字段名 */
    @TableField("column_name")
    private String columnName;

    /** 数据库类型名 */
    @TableField("data_type")
    private String dataType;

    /** 长度/精度 */
    @TableField("column_size")
    private Integer columnSize;

    /** 可否为空：0-否 1-是 */
    @TableField("nullable")
    private Integer nullable;

    /** 是否主键：0-否 1-是 */
    @TableField("is_primary_key")
    private Integer isPrimaryKey;

    /** 关联引用目标表（预留 Caché 箭头补全） */
    @TableField("ref_target_table")
    private String refTargetTable;

    /** 列序号 */
    @TableField("ordinal_position")
    private Integer ordinalPosition;

    /** 字段注释 */
    @TableField("column_comment")
    private String columnComment;

    public Long getTableMetaId() {
        return tableMetaId;
    }

    public void setTableMetaId(Long tableMetaId) {
        this.tableMetaId = tableMetaId;
    }

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public Integer getColumnSize() {
        return columnSize;
    }

    public void setColumnSize(Integer columnSize) {
        this.columnSize = columnSize;
    }

    public Integer getNullable() {
        return nullable;
    }

    public void setNullable(Integer nullable) {
        this.nullable = nullable;
    }

    public Integer getIsPrimaryKey() {
        return isPrimaryKey;
    }

    public void setIsPrimaryKey(Integer isPrimaryKey) {
        this.isPrimaryKey = isPrimaryKey;
    }

    public String getRefTargetTable() {
        return refTargetTable;
    }

    public void setRefTargetTable(String refTargetTable) {
        this.refTargetTable = refTargetTable;
    }

    public Integer getOrdinalPosition() {
        return ordinalPosition;
    }

    public void setOrdinalPosition(Integer ordinalPosition) {
        this.ordinalPosition = ordinalPosition;
    }

    public String getColumnComment() {
        return columnComment;
    }

    public void setColumnComment(String columnComment) {
        this.columnComment = columnComment;
    }

    @Override
    public String toString() {
        return "DsColumnMeta{" +
                "id=" + getId() +
                ", tableMetaId=" + tableMetaId +
                ", columnName='" + columnName + '\'' +
                ", dataType='" + dataType + '\'' +
                ", isPrimaryKey=" + isPrimaryKey +
                ", ordinalPosition=" + ordinalPosition +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
