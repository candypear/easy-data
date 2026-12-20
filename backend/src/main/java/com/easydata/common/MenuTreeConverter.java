package com.easydata.common;

import com.easydata.entity.SysMenu;
import com.easydata.vo.MenuNodeVO;
import com.easydata.vo.MenuPermissionVO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜单树结构转换工具（DIR/MENU/LINK/BUTTON 转为前端 MenuNodeVO + 嵌套 permissions）
 *
 * @author wzq
 * @date 2026-12-20
 */
public final class MenuTreeConverter {

    private MenuTreeConverter() {
    }

    /**
     * 将扁平菜单与按钮实体集合构建为嵌套菜单树
     *
     * @param menus 菜单及按钮实体列表
     * @return 顶级菜单节点树
     */
    public static List<MenuNodeVO> buildMenuTree(List<SysMenu> menus) {
        if (menus == null || menus.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysMenu> sorted = new ArrayList<>(menus);
        sorted.sort(Comparator
                .comparing((SysMenu m) -> m.getSortNo() == null ? 0 : m.getSortNo())
                .thenComparing(m -> m.getId() == null ? 0L : m.getId()));

        Map<Long, List<MenuPermissionVO>> buttonMap = new HashMap<>();
        Map<Long, MenuNodeVO> nodeMap = new HashMap<>();
        List<SysMenu> navMenus = new ArrayList<>();

        for (SysMenu menu : sorted) {
            if ("BUTTON".equalsIgnoreCase(menu.getMenuType())) {
                MenuPermissionVO perm = new MenuPermissionVO();
                perm.setId(menu.getId());
                perm.setName(menu.getTitle());
                perm.setCode(menu.getPermission());
                perm.setStatus(menu.getStatus());
                buttonMap.computeIfAbsent(menu.getParentId(), k -> new ArrayList<>()).add(perm);
            } else {
                navMenus.add(menu);
                MenuNodeVO vo = toMenuNodeVO(menu);
                nodeMap.put(menu.getId(), vo);
            }
        }

        List<MenuNodeVO> roots = new ArrayList<>();
        for (SysMenu menu : navMenus) {
            MenuNodeVO node = nodeMap.get(menu.getId());
            node.setPermissions(buttonMap.getOrDefault(menu.getId(), new ArrayList<>()));
            Long parentId = menu.getParentId();
            if (parentId == null || parentId == 0L || !nodeMap.containsKey(parentId)) {
                roots.add(node);
            } else {
                MenuNodeVO parent = nodeMap.get(parentId);
                if (parent.getChildren() == null) {
                    parent.setChildren(new ArrayList<>());
                }
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    /**
     * 将数据库菜单类型映射为前端枚举
     *
     * @param menuType 数据库类型：DIR/MENU/LINK
     * @return 前端类型：catalog/menu/link
     */
    public static String toFrontendType(String menuType) {
        if (menuType == null) {
            return "menu";
        }
        return switch (menuType.toUpperCase()) {
            case "DIR" -> "catalog";
            case "LINK" -> "link";
            default -> "menu";
        };
    }

    /**
     * 将前端菜单类型映射为数据库枚举
     *
     * @param frontendType 前端类型：catalog/menu/link/button
     * @return 数据库类型：DIR/MENU/LINK/BUTTON
     */
    public static String toDbMenuType(String frontendType) {
        if (frontendType == null) {
            return "MENU";
        }
        return switch (frontendType.toLowerCase()) {
            case "catalog", "dir" -> "DIR";
            case "link" -> "LINK";
            case "button" -> "BUTTON";
            default -> "MENU";
        };
    }

    private static MenuNodeVO toMenuNodeVO(SysMenu menu) {
        MenuNodeVO vo = new MenuNodeVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId() == null || menu.getParentId() == 0L ? null : menu.getParentId());
        vo.setType(toFrontendType(menu.getMenuType()));
        vo.setTitle(menu.getTitle());
        vo.setI18nKey(menu.getI18nKey());
        vo.setIcon(menu.getIcon() == null ? "" : menu.getIcon());
        vo.setPath(menu.getPath() == null ? "" : menu.getPath());
        vo.setComponent(menu.getComponent());
        vo.setSort(menu.getSortNo() == null ? 0 : menu.getSortNo());
        vo.setVisible(Integer.valueOf(1).equals(menu.getVisible()));
        vo.setKeepAlive(Integer.valueOf(1).equals(menu.getKeepAlive()));
        vo.setStatus(menu.getStatus());
        return vo;
    }
}
