package com.easydata.vo;

import java.io.Serializable;

/**
 * 数据源连接测试结果视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceTestVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否连通 */
    private Boolean ok;

    /** 耗时(毫秒) */
    private Long latencyMs;

    /** 目标数据库版本信息 */
    private String dbVersion;

    /** 结果提示语 */
    private String message;

    public DatasourceTestVO() {
    }

    public DatasourceTestVO(Boolean ok, Long latencyMs, String dbVersion, String message) {
        this.ok = ok;
        this.latencyMs = latencyMs;
        this.dbVersion = dbVersion;
        this.message = message;
    }

    public Boolean getOk() {
        return ok;
    }

    public void setOk(Boolean ok) {
        this.ok = ok;
    }

    public Long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getDbVersion() {
        return dbVersion;
    }

    public void setDbVersion(String dbVersion) {
        this.dbVersion = dbVersion;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
