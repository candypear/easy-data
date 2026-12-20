package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 新增/编辑字典项入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DictItemSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属字典编码 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "字典编码不能为空")
    private String dictCode;

    /** 展示标签 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "标签名称不能为空")
    @Size(max = 128, message = "标签名称长度不能超过 128")
    private String label;

    /** 字典值 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "字典值不能为空")
    @Size(max = 128, message = "字典值长度不能超过 128")
    private String value;

    /** 标签色调 */
    private String tone;

    /** 排序号 */
    private Integer sort;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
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
