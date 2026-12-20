package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.MenuSaveDTO;
import com.easydata.dto.ValidationGroups;
import com.easydata.service.SysMenuService;
import com.easydata.vo.MenuNodeVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单与按钮权限管理接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/menus")
public class SysMenuController {

    private final SysMenuService sysMenuService;

    public SysMenuController(SysMenuService sysMenuService) {
        this.sysMenuService = sysMenuService;
    }

    /**
     * 获取完整菜单与按钮权限树
     *
     * @return 菜单树列表
     */
    @GetMapping
    @PreAuthorize("@perm.hasAny('system:menu:list', 'system:role:list', 'system:role:grant')")
    public Result<List<MenuNodeVO>> listMenuTree() {
        return Result.success(sysMenuService.listMenuTree());
    }

    /**
     * 新增目录/菜单/按钮
     *
     * @param dto 新增入参
     * @return 新增后的菜单节点视图
     */
    @PostMapping
    @PreAuthorize("@perm.has('system:menu:add')")
    public Result<MenuNodeVO> saveMenu(@RequestBody @Validated(ValidationGroups.Create.class) MenuSaveDTO dto) {
        return Result.success(sysMenuService.saveMenu(dto));
    }

    /**
     * 修改菜单及内嵌按钮权限
     *
     * @param id  菜单ID
     * @param dto 编辑入参
     * @return 更新后的菜单节点视图
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('system:menu:edit')")
    public Result<MenuNodeVO> updateMenu(@PathVariable Long id,
                                         @RequestBody @Validated(ValidationGroups.Update.class) MenuSaveDTO dto) {
        return Result.success(sysMenuService.updateMenu(id, dto));
    }

    /**
     * 删除菜单（存在子菜单时阻断）
     *
     * @param id 菜单ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('system:menu:delete')")
    public Result<Void> removeMenu(@PathVariable Long id) {
        sysMenuService.removeMenu(id);
        return Result.success();
    }
}
