package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 角色自定义科室数据权限关联实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_role_dept")
public class SysRoleDept extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 角色ID */
    @TableField("role_id")
    private Long roleId;

    /** 授权科室ID */
    @TableField("dept_id")
    private Long deptId;

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    @Override
    public String toString() {
        return "SysRoleDept{" +
                "id=" + getId() +
                ", roleId=" + roleId +
                ", deptId=" + deptId +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
