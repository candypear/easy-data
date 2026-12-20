package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 数据源连接配置实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_datasource")
public class DsDatasource extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据源名称 */
    @TableField("name")
    private String name;

    /** 唯一编码 */
    @TableField("code")
    private String code;

    /** 环境标签：PROD_REPLICA/REPORT/TEST/DW */
    @TableField("env_tag")
    private String envTag;

    /** 绑定 JDBC 驱动ID */
    @TableField("driver_id")
    private Long driverId;

    /** 主机地址 */
    @TableField("host")
    private String host;

    /** 端口 */
    @TableField("port")
    private Integer port;

    /** 库名或命名空间（Caché 填写 Namespace） */
    @TableField("database_or_ns")
    private String databaseOrNs;

    /** 完整 JDBC URL */
    @TableField("jdbc_url")
    private String jdbcUrl;

    /** 数据库账号（建议只读账号） */
    @TableField("username")
    private String username;

    /** AES-256-GCM 加密后的密码密文 */
    @TableField("password_cipher")
    private String passwordCipher;

    /** 连接附加参数JSON */
    @TableField("ext_params_json")
    private String extParamsJson;

    /** 最大连接数 */
    @TableField("max_pool_size")
    private Integer maxPoolSize;

    /** 单次查询超时(秒) */
    @TableField("query_timeout_sec")
    private Integer queryTimeoutSec;

    /** 在线预览最大行数 */
    @TableField("max_preview_rows")
    private Integer maxPreviewRows;

    /** 单次导出最大行数 */
    @TableField("max_export_rows")
    private Integer maxExportRows;

    /** 元数据模式：LAZY_INDEX/ON_DEMAND/FULL */
    @TableField("meta_sync_mode")
    private String metaSyncMode;

    /** Schema白名单与表前缀过滤JSON */
    @TableField("meta_filter_json")
    private String metaFilterJson;

    /** 数据源负责人ID（对接审批流） */
    @TableField("owner_user_id")
    private Long ownerUserId;

    /** 最近元数据同步时间 */
    @TableField("last_sync_time")
    private LocalDateTime lastSyncTime;

    /** 状态：0-停用 1-启用 */
    @TableField("status")
    private Integer status;

    /** 备注 */
    @TableField("remark")
    private String remark;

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

    public String getPasswordCipher() {
        return passwordCipher;
    }

    public void setPasswordCipher(String passwordCipher) {
        this.passwordCipher = passwordCipher;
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

    @Override
    public String toString() {
        return "DsDatasource{" +
                "id=" + getId() +
                ", name='" + name + '\'' +
                ", code='" + code + '\'' +
                ", envTag='" + envTag + '\'' +
                ", driverId=" + driverId +
                ", host='" + host + '\'' +
                ", port=" + port +
                ", databaseOrNs='" + databaseOrNs + '\'' +
                ", username='" + username + '\'' +
                ", maxPoolSize=" + maxPoolSize +
                ", metaSyncMode='" + metaSyncMode + '\'' +
                ", status=" + status +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
