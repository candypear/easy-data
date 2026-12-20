package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 归档前 100 行预览快照实体（物理文件过期后仍可保留用于归档预览）
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("archive_preview_snapshot")
public class ArchivePreviewSnapshot extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联导出记录ID（唯一） */
    @TableField("export_record_id")
    private Long exportRecordId;

    /** 列定义JSON（含 name/originColumn/dataType/masked） */
    @TableField("columns_json")
    private String columnsJson;

    /** 前100行数据JSON数组 */
    @TableField("rows_json")
    private String rowsJson;

    /** 快照行数（<=100） */
    @TableField("row_count")
    private Integer rowCount;

    /** 是否含敏感明文（1-是，普通查看默认二次遮蔽，需专项审计查看） */
    @TableField("is_sensitive_plain")
    private Integer isSensitivePlain;

    public Long getExportRecordId() {
        return exportRecordId;
    }

    public void setExportRecordId(Long exportRecordId) {
        this.exportRecordId = exportRecordId;
    }

    public String getColumnsJson() {
        return columnsJson;
    }

    public void setColumnsJson(String columnsJson) {
        this.columnsJson = columnsJson;
    }

    public String getRowsJson() {
        return rowsJson;
    }

    public void setRowsJson(String rowsJson) {
        this.rowsJson = rowsJson;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public Integer getIsSensitivePlain() {
        return isSensitivePlain;
    }

    public void setIsSensitivePlain(Integer isSensitivePlain) {
        this.isSensitivePlain = isSensitivePlain;
    }
}
