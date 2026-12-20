package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.RolePermissionsDTO;
import com.easydata.dto.RoleSaveDTO;
import com.easydata.entity.SysRole;
import com.easydata.vo.RoleVO;
import com.easydata.vo.UserVO;

import java.util.List;

/**
 * 角色与数据权限服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysRoleService extends IService<SysRole> {

    /**
     * 分页查询角色列表
     *
     * @param page    分页参数
     * @param keyword 关键词，可为空
     * @param status  状态，可为空
     * @return 角色分页结果
     */
    IPage<RoleVO> pageRoles(Page<RoleVO> page, String keyword, Integer status);

    /**
     * 查询单个角色详情
     *
     * @param id 角色ID
     * @return 角色视图
     */
    RoleVO getRoleDetail(Long id);

    /**
     * 新增角色
     *
     * @param dto 新增入参
     * @return 角色视图
     */
    RoleVO saveRole(RoleSaveDTO dto);

    /**
     * 修改角色基础信息
     *
     * @param id  角色ID
     * @param dto 编辑入参
     * @return 角色视图
     */
    RoleVO updateRole(Long id, RoleSaveDTO dto);

    /**
     * 逻辑删除单个角色（内置角色禁删）
     *
     * @param id 角色ID
     */
    void removeRole(Long id);

    /**
     * 批量逻辑删除角色
     *
     * @param ids 角色ID列表
     */
    void removeRolesBatch(List<Long> ids);

    /**
     * 保存角色菜单按钮权限、5 档数据范围与自定义科室
     *
     * @param id  角色ID
     * @param dto 权限配置入参
     * @return 更新后的角色视图
     */
    RoleVO saveRolePermissions(Long id, RolePermissionsDTO dto);

    /**
     * 获取角色成员用户列表
     *
     * @param roleId 角色ID
     * @return 成员列表
     */
    List<UserVO> listRoleMembers(Long roleId);

    /**
     * 批量向角色添加成员
     *
     * @param roleId  角色ID
     * @param userIds 用户ID列表
     */
    void addRoleMembers(Long roleId, List<Long> userIds);

    /**
     * 从角色移除单个成员
     *
     * @param roleId 角色ID
     * @param userId 用户ID
     */
    void removeRoleMember(Long roleId, Long userId);
}
