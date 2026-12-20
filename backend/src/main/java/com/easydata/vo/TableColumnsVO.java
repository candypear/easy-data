package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 单表懒加载字段集合视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class TableColumnsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String schemaName;
    private String tableName;
    private String fullName;
    private String tableComment;
    private Boolean fromCache;
    private List<ColumnMetaVO> columns;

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

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }

    public Boolean getFromCache() {
        return fromCache;
    }

    public void setFromCache(Boolean fromCache) {
        this.fromCache = fromCache;
    }

    public List<ColumnMetaVO> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnMetaVO> columns) {
        this.columns = columns;
    }
}
