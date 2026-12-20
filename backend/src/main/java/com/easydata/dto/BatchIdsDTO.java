package com.easydata.dto;

import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.List;

/**
 * 通用批量ID入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class BatchIdsDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID列表 */
    @NotEmpty(message = "请选择至少一条记录")
    private List<Long> ids;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }
}
