package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;

/**
 * SQL 工作台主动中止查询入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlCancelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 待取消的查询唯一ID */
    @NotBlank(message = "queryId 不能为空")
    private String queryId;

    public String getQueryId() {
        return queryId;
    }

    public void setQueryId(String queryId) {
        this.queryId = queryId;
    }
}
