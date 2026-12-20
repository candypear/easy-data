package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;
import java.util.List;

/**
 * 角色菜单权限与 5 档数据范围保存入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class RolePermissionsDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 授权菜单ID列表 */
    private List<Long> menuIds;

    /** 授权按钮权限码列表 */
    private List<String> permissionCodes;

    /** 5 档数据范围：all / dept_and_sub / dept / self / custom */
    @NotBlank(message = "数据范围不能为空")
    private String dataScope;

    /** 自定义科室ID列表（仅 dataScope = custom 时使用） */
    private List<Long> customDeptIds;

    public List<Long> getMenuIds() {
        return menuIds;
    }

    public void setMenuIds(List<Long> menuIds) {
        this.menuIds = menuIds;
    }

    public List<String> getPermissionCodes() {
        return permissionCodes;
    }

    public void setPermissionCodes(List<String> permissionCodes) {
        this.permissionCodes = permissionCodes;
    }

    public String getDataScope() {
        return dataScope;
    }

    public void setDataScope(String dataScope) {
        this.dataScope = dataScope;
    }

    public List<Long> getCustomDeptIds() {
        return customDeptIds;
    }

    public void setCustomDeptIds(List<Long> customDeptIds) {
        this.customDeptIds = customDeptIds;
    }
}
