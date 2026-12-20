package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 新增/编辑数据源连接配置入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 数据源名称 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "数据源名称不能为空")
    @Size(max = 128, message = "数据源名称长度不能超过 128")
    private String name;

    /** 唯一编码 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "数据源编码不能为空")
    @Size(max = 64, message = "数据源编码长度不能超过 64")
    private String code;

    /** 环境标签：PROD_REPLICA/REPORT/TEST/DW */
    private String envTag;

    /** 绑定 JDBC 驱动ID */
    @NotNull(groups = ValidationGroups.Create.class, message = "请选择 JDBC 驱动")
    private Long driverId;

    /** 主机地址 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "主机地址不能为空")
    private String host;

    /** 端口 */
    @NotNull(groups = ValidationGroups.Create.class, message = "端口不能为空")
    private Integer port;

    /** 库名或命名空间 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "库名或命名空间不能为空")
    private String databaseOrNs;

    /** 完整 JDBC URL（可留空由模板自动拼接） */
    private String jdbcUrl;

    /** 数据库账号 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "数据库账号不能为空")
    private String username;

    /** 数据库明文密码（编辑时留空表示不修改） */
    private String password;

    /** 连接附加参数JSON */
    private String extParamsJson;

    /** 最大连接数 */
    private Integer maxPoolSize;

    /** 查询超时(秒) */
    private Integer queryTimeoutSec;

    /** 预览最大行数 */
    private Integer maxPreviewRows;

    /** 导出最大行数 */
    private Integer maxExportRows;

    /** 元数据模式：LAZY_INDEX/ON_DEMAND/FULL */
    private String metaSyncMode;

    /** Schema白名单与表前缀过滤JSON */
    private String metaFilterJson;

    /** 数据源负责人ID */
    private Long ownerUserId;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 备注 */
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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
}
