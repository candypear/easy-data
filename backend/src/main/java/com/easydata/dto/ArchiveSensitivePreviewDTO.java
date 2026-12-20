package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 专项审计角色申请查看归档明文快照入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ArchiveSensitivePreviewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "审计查看敏感明文必须填写查看理由")
    @Size(min = 5, max = 500, message = "审计查看理由需为 5~500 字符")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
