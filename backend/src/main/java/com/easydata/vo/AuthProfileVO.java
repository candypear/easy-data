package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 当前登录用户 Profile 与权限集合视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class AuthProfileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户基本信息 */
    private UserProfileVO user;

    /** 权限码列表 */
    private List<String> permissions;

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
}
