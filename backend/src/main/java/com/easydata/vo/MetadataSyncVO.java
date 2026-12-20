package com.easydata.vo;

import java.io.Serializable;

/**
 * 元数据同步执行结果视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MetadataSyncVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String syncMode;
    private String syncBatchId;
    private Integer tableCount;
    private Integer columnCount;
    private Long durationMs;
    private String message;

    public String getSyncMode() {
        return syncMode;
    }

    public void setSyncMode(String syncMode) {
        this.syncMode = syncMode;
    }

    public String getSyncBatchId() {
        return syncBatchId;
    }

    public void setSyncBatchId(String syncBatchId) {
        this.syncBatchId = syncBatchId;
    }

    public Integer getTableCount() {
        return tableCount;
    }

    public void setTableCount(Integer tableCount) {
        this.tableCount = tableCount;
    }

    public Integer getColumnCount() {
        return columnCount;
    }

    public void setColumnCount(Integer columnCount) {
        this.columnCount = columnCount;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
