package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 科室视图对象（同时返回 leaderId 与 leaderName）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DeptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 科室ID */
    private Long id;

    /** 父科室ID（根节点为 null） */
    private Long parentId;

    /** 祖级路径 */
    private String ancestors;

    /** 科室名称 */
    private String name;

    /** 科室编码 */
    private String code;

    /** 科室负责人用户ID */
    private Long leaderId;

    /** 科室负责人姓名 */
    private String leaderName;

    /** 联系电话 */
    private String phone;

    /** 排序号 */
    private Integer sort;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 科室类型 */
    private String deptType;

    /** 成员数（含下级科室人员统计） */
    private Integer memberCount;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getDeptType() {
        return deptType;
    }

    public void setDeptType(String deptType) {
        this.deptType = deptType;
    }

    public Integer getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(Integer memberCount) {
        this.memberCount = memberCount;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
