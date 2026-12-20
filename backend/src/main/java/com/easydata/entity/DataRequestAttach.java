package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 工单与受控上传附件实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("data_request_attach")
public class DataRequestAttach extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联工单ID（独立上传/暂未绑定工单时为 0） */
    @TableField("request_id")
    private Long requestId;

    /** 原始文件名 */
    @TableField("file_name")
    private String fileName;

    /** 受控目录存储相对路径 */
    @TableField("file_path")
    private String filePath;

    /** 文件大小（字节） */
    @TableField("file_size")
    private Long fileSize;

    /** MIME 类型 */
    @TableField("mime_type")
    private String mimeType;

    /** 文件 SHA-256 指纹 */
    @TableField("sha256")
    private String sha256;

    /** 上传人ID */
    @TableField("uploader_id")
    private Long uploaderId;

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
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

    @Override
    public String toString() {
        return "DataRequestAttach{" +
                "id=" + getId() +
                ", requestId=" + requestId +
                ", fileName='" + fileName + '\'' +
                ", fileSize=" + fileSize +
                ", mimeType='" + mimeType + '\'' +
                ", uploaderId=" + uploaderId +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
