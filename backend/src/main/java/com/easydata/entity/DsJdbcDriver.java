package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 自定义 JDBC 驱动仓库实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_jdbc_driver")
public class DsJdbcDriver extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 驱动名称 */
    @TableField("name")
    private String name;

    /** 方言：CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER */
    @TableField("db_type")
    private String dbType;

    /** 驱动版本号 */
    @TableField("driver_version")
    private String driverVersion;

    /** Driver 全限定类名 */
    @TableField("driver_class")
    private String driverClass;

    /** JDBC URL 模板 */
    @TableField("url_template")
    private String urlTemplate;

    /** 默认端口 */
    @TableField("default_port")
    private Integer defaultPort;

    /** 上传的 JAR 存储相对路径数组JSON */
    @TableField("jar_paths_json")
    private String jarPathsJson;

    /** 主 JAR SHA-256 指纹 */
    @TableField("sha256")
    private String sha256;

    /** 上传人ID */
    @TableField("uploader_id")
    private Long uploaderId;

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

    public String getDbType() {
        return dbType;
    }

    public void setDbType(String dbType) {
        this.dbType = dbType;
    }

    public String getDriverVersion() {
        return driverVersion;
    }

    public void setDriverVersion(String driverVersion) {
        this.driverVersion = driverVersion;
    }

    public String getDriverClass() {
        return driverClass;
    }

    public void setDriverClass(String driverClass) {
        this.driverClass = driverClass;
    }

    public String getUrlTemplate() {
        return urlTemplate;
    }

    public void setUrlTemplate(String urlTemplate) {
        this.urlTemplate = urlTemplate;
    }

    public Integer getDefaultPort() {
        return defaultPort;
    }

    public void setDefaultPort(Integer defaultPort) {
        this.defaultPort = defaultPort;
    }

    public String getJarPathsJson() {
        return jarPathsJson;
    }

    public void setJarPathsJson(String jarPathsJson) {
        this.jarPathsJson = jarPathsJson;
    }

    public String getSha256() {
        return sha256;
    }

    public void setSha256(String sha256) {
        this.sha256 = sha256;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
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
        return "DsJdbcDriver{" +
                "id=" + getId() +
                ", name='" + name + '\'' +
                ", dbType='" + dbType + '\'' +
                ", driverVersion='" + driverVersion + '\'' +
                ", driverClass='" + driverClass + '\'' +
                ", defaultPort=" + defaultPort +
                ", sha256='" + sha256 + '\'' +
                ", status=" + status +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
