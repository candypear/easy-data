package com.easydata.vo;

import java.io.Serializable;

/**
 * 元数据字段明细视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ColumnMetaVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String columnName;
    private String dataType;
    private Integer columnSize;
    private Boolean nullable;
    private Boolean primaryKey;
    private String refTargetTable;
    private Integer ordinalPosition;
    private String columnComment;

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

    public Boolean getNullable() {
        return nullable;
    }

    public void setNullable(Boolean nullable) {
        this.nullable = nullable;
    }

    public Boolean getPrimaryKey() {
        return primaryKey;
    }

    public void setPrimaryKey(Boolean primaryKey) {
        this.primaryKey = primaryKey;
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
}
