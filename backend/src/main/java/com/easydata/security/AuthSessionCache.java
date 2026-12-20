package com.easydata.security;

import com.easydata.entity.SysMenu;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserToken;
import com.easydata.mapper.SysMenuMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserTokenMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于 Caffeine 的用户鉴权快照与会话吊销本地缓存（无 Redis 方案）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class AuthSessionCache {

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysUserTokenMapper sysUserTokenMapper;

    /** 用户身份、tokenVersion 与权限集合缓存 */
    private final Cache<Long, UserAuthSnapshot> userAuthCache;

    /** 会话有效状态缓存：sid -> true(有效) / false(已吊销或过期) */
    private final Cache<Long, Boolean> sessionActiveCache;

    public AuthSessionCache(SysUserMapper sysUserMapper,
                            SysRoleMapper sysRoleMapper,
                            SysMenuMapper sysMenuMapper,
                            SysUserTokenMapper sysUserTokenMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysUserTokenMapper = sysUserTokenMapper;
        this.userAuthCache = Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
        this.sessionActiveCache = Caffeine.newBuilder()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }

    /**
     * 获取用户鉴权快照（缓存未命中时回源数据库）
     *
     * @param userId 用户ID
     * @return 用户鉴权快照，不存在或已删除返回 null
     */
    public UserAuthSnapshot getUserAuthSnapshot(Long userId) {
        if (userId == null) {
            return null;
        }
        UserAuthSnapshot cached = userAuthCache.getIfPresent(userId);
        if (cached != null) {
            return cached;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        List<SysRole> roles = sysRoleMapper.selectActiveRolesByUserId(userId);
        Set<String> roleCodes = new LinkedHashSet<>();
        boolean isSuperAdmin = Integer.valueOf(1).equals(user.getIsBuiltin());
        for (SysRole role : roles) {
            roleCodes.add(role.getCode());
            if (SUPER_ADMIN_CODE.equalsIgnoreCase(role.getCode())) {
                isSuperAdmin = true;
            }
        }
        Set<String> permissions = new LinkedHashSet<>();
        if (isSuperAdmin) {
            permissions.add("*:*:*");
        }
        List<SysMenu> menus = sysMenuMapper.selectActiveMenusByUserId(userId);
        for (SysMenu menu : menus) {
            if (StringUtils.hasText(menu.getPermission())) {
                permissions.add(menu.getPermission().trim());
            }
        }
        UserAuthSnapshot snapshot = new UserAuthSnapshot(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getDeptId(),
                user.getStatus(),
                user.getTokenVersion(),
                roleCodes,
                permissions,
                isSuperAdmin
        );
        userAuthCache.put(userId, snapshot);
        return snapshot;
    }

    /**
     * 检查指定会话（sid）是否处于有效未吊销状态
     *
     * @param sessionId 会话ID
     * @return 是否有效
     */
    public boolean isSessionActive(Long sessionId) {
        if (sessionId == null) {
            return false;
        }
        Boolean active = sessionActiveCache.getIfPresent(sessionId);
        if (active != null) {
            return active;
        }
        SysUserToken token = sysUserTokenMapper.selectById(sessionId);
        boolean valid = token != null
                && Integer.valueOf(0).equals(token.getRevoked())
                && token.getExpireTime() != null
                && token.getExpireTime().isAfter(LocalDateTime.now());
        sessionActiveCache.put(sessionId, valid);
        return valid;
    }

    /**
     * 标记新签发会话有效
     *
     * @param sessionId 会话ID
     */
    public void markSessionActive(Long sessionId) {
        if (sessionId != null) {
            sessionActiveCache.put(sessionId, Boolean.TRUE);
        }
    }

    /**
     * 立即标记会话已吊销（登出或 Refresh Token 轮换时调用）
     *
     * @param sessionId 会话ID
     */
    public void markSessionRevoked(Long sessionId) {
        if (sessionId != null) {
            sessionActiveCache.put(sessionId, Boolean.FALSE);
        }
    }

    /**
     * 立即驱逐单个用户鉴权缓存（改密、停用、重设角色时调用）
     *
     * @param userId 用户ID
     */
    public void evictUser(Long userId) {
        if (userId != null) {
            userAuthCache.invalidate(userId);
        }
    }

    /**
     * 驱逐全部用户鉴权缓存（角色权限或菜单变更时调用）
     */
    public void evictAllUsers() {
        userAuthCache.invalidateAll();
    }

    /**
     * 用户鉴权缓存快照
     */
    public static class UserAuthSnapshot {

        private final Long userId;
        private final String username;
        private final String realName;
        private final Long deptId;
        private final Integer status;
        private final Integer tokenVersion;
        private final Set<String> roleCodes;
        private final Set<String> permissions;
        private final boolean superAdmin;

        public UserAuthSnapshot(Long userId,
                                String username,
                                String realName,
                                Long deptId,
                                Integer status,
                                Integer tokenVersion,
                                Set<String> roleCodes,
                                Set<String> permissions,
                                boolean superAdmin) {
            this.userId = userId;
            this.username = username;
            this.realName = realName;
            this.deptId = deptId;
            this.status = status;
            this.tokenVersion = tokenVersion;
            this.roleCodes = roleCodes;
            this.permissions = permissions;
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

        public Integer getStatus() {
            return status;
        }

        public Integer getTokenVersion() {
            return tokenVersion;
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
    }
}
