package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.MenuSaveDTO;
import com.easydata.entity.SysMenu;
import com.easydata.vo.MenuNodeVO;

import java.util.List;

/**
 * 菜单与按钮权限服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysMenuService extends IService<SysMenu> {

    /**
     * 获取完整菜单与内嵌按钮权限树
     *
     * @return 菜单树列表
     */
    List<MenuNodeVO> listMenuTree();

    /**
     * 新增目录/菜单/外链/按钮（支持同步创建内嵌按钮权限）
     *
     * @param dto 新增入参
     * @return 新增后的菜单节点视图
     */
    MenuNodeVO saveMenu(MenuSaveDTO dto);

    /**
     * 修改菜单及内嵌按钮权限
     *
     * @param id  菜单ID
     * @param dto 编辑入参
     * @return 更新后的菜单节点视图
     */
    MenuNodeVO updateMenu(Long id, MenuSaveDTO dto);

    /**
     * 删除菜单（存在子菜单时阻断）
     *
     * @param id 菜单ID
     */
    void removeMenu(Long id);
}
