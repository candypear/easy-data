package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 导出文件下载审计日志视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DataDownloadLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long exportRecordId;
    private String requestNo;
    private String requestTitle;
    private Long downloaderId;
    private String downloaderName;
    private LocalDateTime downloadTime;
    private String clientIp;
    private String fileSha256;
    private String result;
    private String denyReason;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExportRecordId() {
        return exportRecordId;
    }

    public void setExportRecordId(Long exportRecordId) {
        this.exportRecordId = exportRecordId;
    }

    public String getRequestNo() {
        return requestNo;
    }

    public void setRequestNo(String requestNo) {
        this.requestNo = requestNo;
    }

    public String getRequestTitle() {
        return requestTitle;
    }

    public void setRequestTitle(String requestTitle) {
        this.requestTitle = requestTitle;
    }

    public Long getDownloaderId() {
        return downloaderId;
    }

    public void setDownloaderId(Long downloaderId) {
        this.downloaderId = downloaderId;
    }

    public String getDownloaderName() {
        return downloaderName;
    }

    public void setDownloaderName(String downloaderName) {
        this.downloaderName = downloaderName;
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
