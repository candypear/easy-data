package com.easydata.vo;

import java.io.Serializable;

/**
 * 受控文件上传结果视图对象（兼容前端 api.config.ts UploadResult）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class FileUploadVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件ID */
    private Long id;

    /** 鉴权下载URL（/api/files/{id}/download） */
    private String url;

    /** 原始文件名 */
    private String name;

    /** 文件大小（字节） */
    private Long size;

    /** SHA-256 指纹 */
    private String sha256;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public String getSha256() {
        return sha256;
    }

    public void setSha256(String sha256) {
        this.sha256 = sha256;
    }
}
