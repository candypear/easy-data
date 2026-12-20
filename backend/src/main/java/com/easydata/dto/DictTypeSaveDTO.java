package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 新增/编辑字典类型入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DictTypeSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典名称 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "字典名称不能为空")
    @Size(max = 128, message = "字典名称长度不能超过 128")
    private String name;

    /** 字典编码 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "字典编码不能为空")
    @Size(max = 64, message = "字典编码长度不能超过 64")
    private String code;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
