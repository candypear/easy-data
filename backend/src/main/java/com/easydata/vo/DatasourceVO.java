package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据源配置视图对象（严禁包含密码字段）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String code;
    private String envTag;
    private Long driverId;
    private String driverName;
    private String dbType;
    private String host;
    private Integer port;
    private String databaseOrNs;
    private String jdbcUrl;
    private String username;
    private Boolean hasPassword;
    private String extParamsJson;
    private Integer maxPoolSize;
    private Integer queryTimeoutSec;
    private Integer maxPreviewRows;
    private Integer maxExportRows;
    private String metaSyncMode;
    private String metaFilterJson;
    private Long ownerUserId;
    private String ownerUserName;
    private LocalDateTime lastSyncTime;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getEnvTag() {
        return envTag;
    }

    public void setEnvTag(String envTag) {
        this.envTag = envTag;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public String getDbType() {
        return dbType;
    }

    public void setDbType(String dbType) {
        this.dbType = dbType;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getDatabaseOrNs() {
        return databaseOrNs;
    }

    public void setDatabaseOrNs(String databaseOrNs) {
        this.databaseOrNs = databaseOrNs;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public void setJdbcUrl(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Boolean getHasPassword() {
        return hasPassword;
    }

    public void setHasPassword(Boolean hasPassword) {
        this.hasPassword = hasPassword;
    }

    public String getExtParamsJson() {
        return extParamsJson;
    }

    public void setExtParamsJson(String extParamsJson) {
        this.extParamsJson = extParamsJson;
    }

    public Integer getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(Integer maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    public Integer getQueryTimeoutSec() {
        return queryTimeoutSec;
    }

    public void setQueryTimeoutSec(Integer queryTimeoutSec) {
        this.queryTimeoutSec = queryTimeoutSec;
    }

    public Integer getMaxPreviewRows() {
        return maxPreviewRows;
    }

    public void setMaxPreviewRows(Integer maxPreviewRows) {
        this.maxPreviewRows = maxPreviewRows;
    }

    public Integer getMaxExportRows() {
        return maxExportRows;
    }

    public void setMaxExportRows(Integer maxExportRows) {
        this.maxExportRows = maxExportRows;
    }

    public String getMetaSyncMode() {
        return metaSyncMode;
    }

    public void setMetaSyncMode(String metaSyncMode) {
        this.metaSyncMode = metaSyncMode;
    }

    public String getMetaFilterJson() {
        return metaFilterJson;
    }

    public void setMetaFilterJson(String metaFilterJson) {
        this.metaFilterJson = metaFilterJson;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getOwnerUserName() {
        return ownerUserName;
    }

    public void setOwnerUserName(String ownerUserName) {
        this.ownerUserName = ownerUserName;
    }

    public LocalDateTime getLastSyncTime() {
        return lastSyncTime;
    }

    public void setLastSyncTime(LocalDateTime lastSyncTime) {
        this.lastSyncTime = lastSyncTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
