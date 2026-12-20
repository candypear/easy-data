package com.easydata.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 * 新增/编辑用户入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录账号/工号 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "登录账号不能为空")
    @Size(max = 64, message = "账号长度不能超过 64")
    private String username;

    /** 真实姓名（映射 real_name） */
    @NotBlank(groups = ValidationGroups.Create.class, message = "用户姓名不能为空")
    @Size(max = 64, message = "姓名长度不能超过 64")
    private String name;

    /** 初始密码（新增时可选，留空使用默认初始密码） */
    @Size(min = 8, max = 64, message = "密码长度需在 8 到 64 个字符之间")
    private String password;

    /** 所属科室ID */
    @NotNull(groups = ValidationGroups.Create.class, message = "所属科室不能为空")
    private Long deptId;

    /** 手机号 */
    @Size(max = 32, message = "手机号长度不能超过 32")
    private String phone;

    /** 电子邮箱 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过 128")
    private String email;

    /** 头像URL */
    @Size(max = 512, message = "头像地址长度不能超过 512")
    private String avatar;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 角色ID列表 */
    private List<Long> roleIds;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
