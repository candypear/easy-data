package com.easydata.security;

import org.springframework.stereotype.Component;

/**
 * 方法级权限表达式校验器，配合 @PreAuthorize("@perm.has('...')") 使用
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component("perm")
public class PermissionService {

    /**
     * 校验当前登录用户是否具备指定权限码
     *
     * @param permission 权限码
     * @return 是否放行
     */
    public boolean has(String permission) {
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        return loginUser != null && loginUser.hasPermission(permission);
    }

    /**
     * 校验当前登录用户是否具备任一权限码
     *
     * @param permissions 权限码数组
     * @return 是否放行
     */
    public boolean hasAny(String... permissions) {
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser == null) {
            return false;
        }
        if (loginUser.isSuperAdmin()) {
            return true;
        }
        if (permissions == null) {
            return false;
        }
        for (String p : permissions) {
            if (loginUser.hasPermission(p)) {
                return true;
            }
        }
        return false;
    }
}
