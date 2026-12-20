package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 新增/编辑科室入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DeptSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 父科室ID（顶级为 null 或 0） */
    private Long parentId;

    /** 科室名称 */
    @NotBlank(message = "科室名称不能为空")
    @Size(max = 128, message = "科室名称长度不能超过 128")
    private String name;

    /** 科室编码 */
    @Size(max = 64, message = "科室编码长度不能超过 64")
    private String code;

    /** 科室类型：HOSPITAL/CENTER/CLINICAL/TECH/ADMIN */
    private String deptType;

    /** 科室负责人用户ID */
    private Long leaderId;

    /** 科室负责人姓名（兼容未传 leaderId 时的名称匹配） */
    private String leaderName;

    /** 联系电话 */
    @Size(max = 32, message = "联系电话长度不能超过 32")
    private String phone;

    /** 排序号 */
    private Integer sort;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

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

    public String getLeaderName() {
        return leaderName;
    }

    public void setLeaderName(String leaderName) {
        this.leaderName = leaderName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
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
