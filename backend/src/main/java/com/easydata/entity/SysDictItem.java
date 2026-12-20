package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 字典项明细实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_dict_item")
public class SysDictItem extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联字典编码 */
    @TableField("dict_code")
    private String dictCode;

    /** 展示标签 */
    @TableField("label")
    private String label;

    /** 字典值 */
    @TableField("value")
    private String value;

    /** 标签色调：success/warning/error/info/default */
    @TableField("tone")
    private String tone;

    /** 排序号 */
    @TableField("sort_no")
    private Integer sortNo;

    /** 状态：0-停用 1-启用 */
    @TableField("status")
    private Integer status;

    /** 备注 */
    @TableField("remark")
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

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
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

    @Override
    public String toString() {
        return "SysDictItem{" +
                "id=" + getId() +
                ", dictCode='" + dictCode + '\'' +
                ", label='" + label + '\'' +
                ", value='" + value + '\'' +
                ", tone='" + tone + '\'' +
                ", sortNo=" + sortNo +
                ", status=" + status +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
