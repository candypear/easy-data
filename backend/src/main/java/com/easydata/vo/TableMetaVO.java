package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据表索引视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class TableMetaVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String schemaName;
    private String tableName;
    private String fullName;
    private String tableType;
    private String tableComment;
    private Boolean colsSynced;
    private LocalDateTime colsSyncTime;
    private Boolean pinned;
    private Long pinId;
    private String pinScope;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public Boolean getColsSynced() {
        return colsSynced;
    }

    public void setColsSynced(Boolean colsSynced) {
        this.colsSynced = colsSynced;
    }

    public LocalDateTime getColsSyncTime() {
        return colsSyncTime;
    }

    public void setColsSyncTime(LocalDateTime colsSyncTime) {
        this.colsSyncTime = colsSyncTime;
    }

    public Boolean getPinned() {
        return pinned;
    }

    public void setPinned(Boolean pinned) {
        this.pinned = pinned;
    }

    public Long getPinId() {
        return pinId;
    }

    public void setPinId(Long pinId) {
        this.pinId = pinId;
    }

    public String getPinScope() {
        return pinScope;
    }

    public void setPinScope(String pinScope) {
        this.pinScope = pinScope;
    }
}
