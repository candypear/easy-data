package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 科室/组织架构实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_dept")
public class SysDept extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 父科室ID，根节点为0 */
    @TableField("parent_id")
    private Long parentId;

    /** 祖级路径，逗号分隔如0,1,3 */
    @TableField("ancestors")
    private String ancestors;

    /** 科室编码 */
    @TableField("code")
    private String code;

    /** 科室名称 */
    @TableField("name")
    private String name;

    /** 科室类型：HOSPITAL/CENTER/CLINICAL/TECH/ADMIN */
    @TableField("dept_type")
    private String deptType;

    /** 科室负责人用户ID */
    @TableField("leader_id")
    private Long leaderId;

    /** 联系电话 */
    @TableField("phone")
    private String phone;

    /** 排序号 */
    @TableField("sort_no")
    private Integer sortNo;

    /** 状态：0-停用 1-启用 */
    @TableField("status")
    private Integer status;

    /** 备注 */
    @TableField("remark")
    private String remark;

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getAncestors() {
        return ancestors;
    }

    public void setAncestors(String ancestors) {
        this.ancestors = ancestors;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDeptType() {
        return deptType;
    }

    public void setDeptType(String deptType) {
        this.deptType = deptType;
    }

    public Long getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(Long leaderId) {
        this.leaderId = leaderId;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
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
        return "SysDept{" +
                "id=" + getId() +
                ", parentId=" + parentId +
                ", ancestors='" + ancestors + '\'' +
                ", code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", deptType='" + deptType + '\'' +
                ", leaderId=" + leaderId +
                ", phone='" + phone + '\'' +
                ", sortNo=" + sortNo +
                ", status=" + status +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
