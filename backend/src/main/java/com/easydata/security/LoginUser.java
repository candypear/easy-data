package com.easydata.security;

import java.io.Serializable;
import java.util.Collections;
import java.util.Set;

/**
 * 当前登录用户上下文主体
 *
 * @author wzq
 * @date 2026-12-20
 */
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private final Long userId;

    /** 登录账号 */
    private final String username;

    /** 真实姓名 */
    private final String realName;

    /** 所属科室ID */
    private final Long deptId;

    /** 当前令牌版本号 */
    private final Integer tokenVersion;

    /** 当前会话ID（对应 sys_user_token.id） */
    private final Long sessionId;

    /** 角色编码集合 */
    private final Set<String> roleCodes;

    /** 权限码集合 */
    private final Set<String> permissions;

    /** 是否超级管理员 */
    private final boolean superAdmin;

    public LoginUser(Long userId,
                     String username,
                     String realName,
                     Long deptId,
                     Integer tokenVersion,
                     Long sessionId,
                     Set<String> roleCodes,
                     Set<String> permissions,
                     boolean superAdmin) {
        this.userId = userId;
        this.username = username;
        this.realName = realName;
        this.deptId = deptId;
        this.tokenVersion = tokenVersion;
        this.sessionId = sessionId;
        this.roleCodes = roleCodes == null ? Collections.emptySet() : Collections.unmodifiableSet(roleCodes);
        this.permissions = permissions == null ? Collections.emptySet() : Collections.unmodifiableSet(permissions);
        this.superAdmin = superAdmin;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public Long getDeptId() {
        return deptId;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public Set<String> getRoleCodes() {
        return roleCodes;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public boolean isSuperAdmin() {
        return superAdmin;
    }

    /**
     * 判断是否拥有指定权限码
     *
     * @param permission 权限码
     * @return 是否拥有
     */
    public boolean hasPermission(String permission) {
        if (superAdmin || permissions.contains("*:*:*")) {
            return true;
        }
        return permission != null && permissions.contains(permission);
    }
}
