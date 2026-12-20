package com.easydata.dto;

import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.List;

/**
 * 批量分配用户角色入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserBatchRolesDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID列表 */
    @NotEmpty(message = "请选择至少一个用户")
    private List<Long> userIds;

    /** 角色ID列表 */
    private List<Long> roleIds;

    /** 分配模式：append-追加 replace-覆盖 */
    private String mode = "replace";

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
