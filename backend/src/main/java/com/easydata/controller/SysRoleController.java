package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.BatchIdsDTO;
import com.easydata.dto.RoleMembersDTO;
import com.easydata.dto.RolePermissionsDTO;
import com.easydata.dto.RoleSaveDTO;
import com.easydata.service.SysRoleService;
import com.easydata.vo.RoleVO;
import com.easydata.vo.UserVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与数据权限管理接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/roles")
public class SysRoleController {

    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    /**
     * 分页查询角色列表
     *
     * @param page    分页参数（current、size）
     * @param keyword 关键词，可为空
     * @param status  状态，可为空
     * @return 角色分页结果
     */
    @GetMapping
    @PreAuthorize("@perm.hasAny('system:role:list', 'system:user:list', 'workflow:def:list', 'datasource:source:grant')")
    public Result<IPage<RoleVO>> pageRoles(
            Page<RoleVO> page,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(sysRoleService.pageRoles(page, keyword, status));
    }

    /**
     * 查询单个角色详情
     *
     * @param id 角色ID
     * @return 角色视图
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('system:role:list')")
    public Result<RoleVO> getRole(@PathVariable Long id) {
        return Result.success(sysRoleService.getRoleDetail(id));
    }

    /**
     * 新增角色
     *
     * @param dto 新增入参
     * @return 新增后的角色视图
     */
    @PostMapping
    @PreAuthorize("@perm.has('system:role:add')")
    public Result<RoleVO> saveRole(@RequestBody @Validated RoleSaveDTO dto) {
        return Result.success(sysRoleService.saveRole(dto));
    }

    /**
     * 修改角色基础信息
     *
     * @param id  角色ID
     * @param dto 编辑入参
     * @return 更新后的角色视图
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('system:role:edit')")
    public Result<RoleVO> updateRole(@PathVariable Long id,
                                     @RequestBody @Validated RoleSaveDTO dto) {
        return Result.success(sysRoleService.updateRole(id, dto));
    }

    /**
     * 删除单个角色
     *
     * @param id 角色ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('system:role:delete')")
    public Result<Void> removeRole(@PathVariable Long id) {
        sysRoleService.removeRole(id);
        return Result.success();
    }

    /**
     * 批量删除角色
     *
     * @param dto ID列表入参
     * @return 操作结果
     */
    @DeleteMapping("/batch")
    @PreAuthorize("@perm.has('system:role:delete')")
    public Result<Void> removeRolesBatch(@RequestBody @Validated BatchIdsDTO dto) {
        sysRoleService.removeRolesBatch(dto.getIds());
        return Result.success();
    }

    /**
     * 保存角色菜单按钮权限、5 档数据范围与自定义科室
     *
     * @param id  角色ID
     * @param dto 权限配置入参
     * @return 更新后的角色视图
     */
    @PutMapping("/{id}/permissions")
    @PreAuthorize("@perm.hasAny('system:role:edit', 'system:role:grant')")
    public Result<RoleVO> savePermissions(@PathVariable Long id,
                                          @RequestBody @Validated RolePermissionsDTO dto) {
        return Result.success(sysRoleService.saveRolePermissions(id, dto));
    }

    /**
     * 获取角色成员列表
     *
     * @param id 角色ID
     * @return 成员用户列表
     */
    @GetMapping("/{id}/members")
    @PreAuthorize("@perm.has('system:role:list')")
    public Result<List<UserVO>> listMembers(@PathVariable Long id) {
        return Result.success(sysRoleService.listRoleMembers(id));
    }

    /**
     * 批量添加角色成员
     *
     * @param id  角色ID
     * @param dto 用户ID列表入参
     * @return 操作结果
     */
    @PostMapping("/{id}/members")
    @PreAuthorize("@perm.hasAny('system:role:edit', 'system:role:grant')")
    public Result<Void> addMembers(@PathVariable Long id,
                                   @RequestBody @Validated RoleMembersDTO dto) {
        sysRoleService.addRoleMembers(id, dto.getUserIds());
        return Result.success();
    }

    /**
     * 移出单个角色成员
     *
     * @param id     角色ID
     * @param userId 用户ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize("@perm.hasAny('system:role:edit', 'system:role:grant')")
    public Result<Void> removeMember(@PathVariable Long id,
                                     @PathVariable Long userId) {
        sysRoleService.removeRoleMember(id, userId);
        return Result.success();
    }
}
