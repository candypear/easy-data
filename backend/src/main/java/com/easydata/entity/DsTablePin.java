package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 常用/星标数据表实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_table_pin")
public class DsTablePin extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** Schema名 */
    @TableField("schema_name")
    private String schemaName;

    /** 表名 */
    @TableField("table_name")
    private String tableName;

    /** 范围：GLOBAL-管理员推荐 PERSONAL-个人星标 */
    @TableField("scope")
    private String scope;

    /** 用户ID（GLOBAL 固定为 0） */
    @TableField("user_id")
    private Long userId;

    /** 排序号 */
    @TableField("sort_no")
    private Integer sortNo;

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

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    @Override
    public String toString() {
        return "DsTablePin{" +
                "id=" + getId() +
                ", datasourceId=" + datasourceId +
                ", schemaName='" + schemaName + '\'' +
                ", tableName='" + tableName + '\'' +
                ", scope='" + scope + '\'' +
                ", userId=" + userId +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
