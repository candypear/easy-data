package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 登录响应视图对象（双 Token + 用户信息 + 权限 + 动态菜单）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 访问令牌 */
    private String accessToken;

    /** 刷新令牌 */
    private String refreshToken;

    /** 当前用户信息 */
    private UserProfileVO user;

    /** 权限码集合 */
    private List<String> permissions;

    /** 动态菜单树 */
    private List<MenuNodeVO> menus;

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public UserProfileVO getUser() {
        return user;
    }

    public void setUser(UserProfileVO user) {
        this.user = user;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }

    public List<MenuNodeVO> getMenus() {
        return menus;
    }

    public void setMenus(List<MenuNodeVO> menus) {
        this.menus = menus;
    }
}
