package com.easydata.dto;

import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.List;

/**
 * 角色批量添加成员入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class RoleMembersDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID列表 */
    @NotEmpty(message = "请选择至少一名用户")
    private List<Long> userIds;

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }
}
