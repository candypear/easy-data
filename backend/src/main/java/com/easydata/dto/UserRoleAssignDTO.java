package com.easydata.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 分配单个用户角色入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserRoleAssignDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色ID列表 */
    private List<Long> roleIds;

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}
