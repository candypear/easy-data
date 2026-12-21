package com.easydata.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 科室导入预校验单行视图
 *
 * @author wzq
 * @date 2026-12-21
 */
public class DeptImportRowVO {

    /** Excel 物理行号（从 1 开始） */
    private Integer rowNum;

    /** 科室编码 */
    private String code;

    /** 科室名称 */
    private String name;

    /** 上级科室编码（空表示根节点） */
    private String parentCode;

    /** 上级科室名称（解析自文件或现有库） */
    private String resolvedParentName;

    /** 若发生上级变更，记录原上级编码 */
    private String oldParentCode;

    /** 规范化科室类型码 */
    private String deptType;

    /** 科室类型中文标签 */
    private String deptTypeLabel;

    /** 负责人账号 */
    private String leaderUsername;

    /** 负责人姓名（用户输入或解析结果） */
    private String leaderName;

    /** 联系电话 */
    private String phone;

    /** 排序号 */
    private Integer sort;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 动作类型：CREATE / UPDATE / MOVE / SKIP / ERROR */
    private String action;

    /** 行级错误列表 */
    private List<String> errors = new ArrayList<>();

    /** 非阻断告警列表 */
    private List<String> warnings = new ArrayList<>();

    public Integer getRowNum() {
        return rowNum;
    }

    public void setRowNum(Integer rowNum) {
        this.rowNum = rowNum;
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

    public String getParentCode() {
        return parentCode;
    }

    public void setParentCode(String parentCode) {
        this.parentCode = parentCode;
    }

    public String getResolvedParentName() {
        return resolvedParentName;
    }

    public void setResolvedParentName(String resolvedParentName) {
        this.resolvedParentName = resolvedParentName;
    }

    public String getOldParentCode() {
        return oldParentCode;
    }

    public void setOldParentCode(String oldParentCode) {
        this.oldParentCode = oldParentCode;
    }

    public String getDeptType() {
        return deptType;
    }

    public void setDeptType(String deptType) {
        this.deptType = deptType;
    }

    public String getDeptTypeLabel() {
        return deptTypeLabel;
    }

    public void setDeptTypeLabel(String deptTypeLabel) {
        this.deptTypeLabel = deptTypeLabel;
    }

    public String getLeaderUsername() {
        return leaderUsername;
    }

    public void setLeaderUsername(String leaderUsername) {
        this.leaderUsername = leaderUsername;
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

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }
}
