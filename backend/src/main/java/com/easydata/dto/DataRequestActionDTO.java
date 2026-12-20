package com.easydata.dto;

import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 工单撤回/催办或导出任务释放/完成通用附言入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DataRequestActionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 1000, message = "说明内容不能超过1000字符")
    private String comment;

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
