package com.easydata.vo;

import java.io.Serializable;

/**
 * 5 类数据库方言默认模板视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class JdbcDriverTemplateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 方言编码：CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER */
    private String dbType;

    /** 展示名称 */
    private String label;

    /** 默认 Driver 类名 */
    private String driverClass;

    /** 默认 JDBC URL 模板 */
    private String urlTemplate;

    /** 默认端口 */
    private Integer defaultPort;

    /** 连接活性测试语句 */
    private String testQuery;

    /** 提示说明 */
    private String hint;

    public JdbcDriverTemplateVO(String dbType,
                                String label,
                                String driverClass,
                                String urlTemplate,
                                Integer defaultPort,
                                String testQuery,
                                String hint) {
        this.dbType = dbType;
        this.label = label;
        this.driverClass = driverClass;
        this.urlTemplate = urlTemplate;
        this.defaultPort = defaultPort;
        this.testQuery = testQuery;
        this.hint = hint;
    }

    public String getDbType() {
        return dbType;
    }

    public void setDbType(String dbType) {
        this.dbType = dbType;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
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

    public String getTestQuery() {
        return testQuery;
    }

    public void setTestQuery(String testQuery) {
        this.testQuery = testQuery;
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint;
    }
}
