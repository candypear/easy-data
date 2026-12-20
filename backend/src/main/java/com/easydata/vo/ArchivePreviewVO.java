package com.easydata.vo;

import com.easydata.pipeline.ColumnSchema;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 归档前 100 行快照预览视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ArchivePreviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long exportRecordId;
    private List<ColumnSchema> columns;
    private List<Map<String, Object>> rows;
    private Integer rowCount;
    private boolean sensitivePlain;
    private boolean doubleMasked;
    private boolean fileExpired;

    public Long getExportRecordId() {
        return exportRecordId;
    }

    public void setExportRecordId(Long exportRecordId) {
        this.exportRecordId = exportRecordId;
    }

    public List<ColumnSchema> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnSchema> columns) {
        this.columns = columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, Object>> rows) {
        this.rows = rows;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public boolean isSensitivePlain() {
        return sensitivePlain;
    }

    public void setSensitivePlain(boolean sensitivePlain) {
        this.sensitivePlain = sensitivePlain;
    }

    public boolean isDoubleMasked() {
        return doubleMasked;
    }

    public void setDoubleMasked(boolean doubleMasked) {
        this.doubleMasked = doubleMasked;
    }

    public boolean isFileExpired() {
        return fileExpired;
    }

    public void setFileExpired(boolean fileExpired) {
        this.fileExpired = fileExpired;
    }
}
