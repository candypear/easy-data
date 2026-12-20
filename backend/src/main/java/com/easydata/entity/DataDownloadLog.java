package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 导出文件下载审计日志实体（成功与拒绝均强制留痕）
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("data_download_log")
public class DataDownloadLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("export_record_id")
    private Long exportRecordId;

    @TableField("downloader_id")
    private Long downloaderId;

    @TableField("download_time")
    private LocalDateTime downloadTime;

    @TableField("client_ip")
    private String clientIp;

    @TableField("file_sha256")
    private String fileSha256;

    /** 结果：SUCCESS / DENIED */
    @TableField("result")
    private String result;

    @TableField("deny_reason")
    private String denyReason;

    public Long getExportRecordId() {
        return exportRecordId;
    }

    public void setExportRecordId(Long exportRecordId) {
        this.exportRecordId = exportRecordId;
    }

    public Long getDownloaderId() {
        return downloaderId;
    }

    public void setDownloaderId(Long downloaderId) {
        this.downloaderId = downloaderId;
    }

    public LocalDateTime getDownloadTime() {
        return downloadTime;
    }

    public void setDownloadTime(LocalDateTime downloadTime) {
        this.downloadTime = downloadTime;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String getFileSha256() {
        return fileSha256;
    }

    public void setFileSha256(String fileSha256) {
        this.fileSha256 = fileSha256;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getDenyReason() {
        return denyReason;
    }

    public void setDenyReason(String denyReason) {
        this.denyReason = denyReason;
    }
}
