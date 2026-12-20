package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;

/**
 * 新增常用/星标表入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class TablePinDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Schema/命名空间 */
    private String schemaName;

    /** 表名 */
    @NotBlank(message = "表名不能为空")
    private String tableName;

    /** 范围：PERSONAL-个人星标 GLOBAL-管理员推荐 */
    private String scope = "PERSONAL";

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

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }
}
