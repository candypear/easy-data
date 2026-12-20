package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 * 保存前测试数据源连接入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceTestDraftDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 可选已保存数据源ID（编辑未修改密码时复用已加密密码） */
    private Long id;

    /** 绑定驱动ID */
    @NotNull(message = "请选择 JDBC 驱动")
    private Long driverId;

    /** 主机地址 */
    private String host;

    /** 端口 */
    private Integer port;

    /** 库名或命名空间 */
    private String databaseOrNs;

    /** 完整 JDBC URL（可空，由模板拼接） */
    private String jdbcUrl;

    /** 账号 */
    @NotBlank(message = "数据库账号不能为空")
    private String username;

    /** 明文密码（编辑已有数据源且留空时回退密文解密） */
    private String password;

    /** 附加连接参数 JSON */
    private String extParamsJson;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
}
