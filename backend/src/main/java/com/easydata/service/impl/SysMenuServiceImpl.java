package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.MenuTreeConverter;
import com.easydata.common.ResultCode;
import com.easydata.dto.MenuSaveDTO;
import com.easydata.entity.SysMenu;
import com.easydata.entity.SysRoleMenu;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysMenuMapper;
import com.easydata.mapper.SysRoleMenuMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysMenuService;
import com.easydata.vo.MenuNodeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 菜单与按钮权限服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysAuditLogService sysAuditLogService;
    private final AuthSessionCache authSessionCache;

    public SysMenuServiceImpl(SysRoleMenuMapper sysRoleMenuMapper,
                              SysAuditLogService sysAuditLogService,
                              AuthSessionCache authSessionCache) {
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysAuditLogService = sysAuditLogService;
        this.authSessionCache = authSessionCache;
    }

    @Override
    public List<MenuNodeVO> listMenuTree() {
        List<SysMenu> all = list(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
        return MenuTreeConverter.buildMenuTree(all);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MenuNodeVO saveMenu(MenuSaveDTO dto) {
        SysMenu menu = new SysMenu();
        menu.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        menu.setMenuType(MenuTreeConverter.toDbMenuType(dto.getType()));
        menu.setTitle(dto.getTitle().trim());
        menu.setI18nKey(dto.getI18nKey());
        menu.setIcon(dto.getIcon() == null ? "" : dto.getIcon().trim());
        menu.setPath(dto.getPath() == null ? "" : dto.getPath().trim());
        menu.setComponent(dto.getComponent());
        menu.setPermission(dto.getPermission());
        menu.setSortNo(dto.getSort() == null ? 0 : dto.getSort());
        menu.setVisible(Boolean.FALSE.equals(dto.getVisible()) ? 0 : 1);
        menu.setKeepAlive(Boolean.FALSE.equals(dto.getKeepAlive()) ? 0 : 1);
        menu.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(menu);

        if (dto.getPermissions() != null && !"BUTTON".equals(menu.getMenuType())) {
            syncButtons(menu.getId(), dto.getPermissions());
        }
        authSessionCache.evictAllUsers();
        sysAuditLogService.record("MENU", "CREATE", "MENU", String.valueOf(menu.getId()),
                Map.of("title", menu.getTitle(), "type", menu.getMenuType()), "SUCCESS", null);
        return findNodeInTree(menu.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MenuNodeVO updateMenu(Long id, MenuSaveDTO dto) {
        SysMenu existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "菜单不存在");
        }
        if (dto.getParentId() != null && dto.getParentId().equals(id)) {
            throw new BusinessException("上级菜单不能设为自己");
        }
        if (dto.getParentId() != null) {
            existing.setParentId(dto.getParentId());
        } else if (dto.getType() != null && "catalog".equalsIgnoreCase(dto.getType()) && existing.getParentId() == null) {
            existing.setParentId(0L);
        }
        if (StringUtils.hasText(dto.getType())) {
            existing.setMenuType(MenuTreeConverter.toDbMenuType(dto.getType()));
        }
        if (StringUtils.hasText(dto.getTitle())) {
            existing.setTitle(dto.getTitle().trim());
        }
        if (dto.getI18nKey() != null) {
            existing.setI18nKey(dto.getI18nKey());
        }
        if (dto.getIcon() != null) {
            existing.setIcon(dto.getIcon().trim());
        }
        if (dto.getPath() != null) {
            existing.setPath(dto.getPath().trim());
        }
        if (dto.getComponent() != null) {
            existing.setComponent(dto.getComponent());
        }
        if (dto.getPermission() != null) {
            existing.setPermission(dto.getPermission());
        }
        if (dto.getSort() != null) {
            existing.setSortNo(dto.getSort());
        }
        if (dto.getVisible() != null) {
            existing.setVisible(dto.getVisible() ? 1 : 0);
        }
        if (dto.getKeepAlive() != null) {
            existing.setKeepAlive(dto.getKeepAlive() ? 1 : 0);
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        updateById(existing);

        if (dto.getPermissions() != null && !"BUTTON".equals(existing.getMenuType())) {
            syncButtons(id, dto.getPermissions());
        }
        authSessionCache.evictAllUsers();
        sysAuditLogService.record("MENU", "UPDATE", "MENU", String.valueOf(id),
                Map.of("title", existing.getTitle()), "SUCCESS", null);
        return findNodeInTree(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMenu(Long id) {
        SysMenu existing = getById(id);
        if (existing == null) {
            return;
        }
        long childNavCount = count(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getParentId, id)
                .ne(SysMenu::getMenuType, "BUTTON"));
        if (childNavCount > 0) {
            throw new BusinessException("存在下级子菜单，请先删除子菜单");
        }
        // 删除挂载在该菜单下的按钮权限及角色关联
        List<SysMenu> buttons = list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getParentId, id)
                .eq(SysMenu::getMenuType, "BUTTON"));
        List<Long> toDeleteIds = new ArrayList<>();
        toDeleteIds.add(id);
        for (SysMenu btn : buttons) {
            toDeleteIds.add(btn.getId());
        }
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getMenuId, toDeleteIds));
        removeBatchByIds(toDeleteIds);
        authSessionCache.evictAllUsers();
        sysAuditLogService.record("MENU", "DELETE", "MENU", String.valueOf(id),
                Map.of("title", existing.getTitle()), "SUCCESS", null);
    }

    private void syncButtons(Long parentMenuId, List<MenuSaveDTO.ButtonPermItem> incoming) {
        List<SysMenu> existingButtons = list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getParentId, parentMenuId)
                .eq(SysMenu::getMenuType, "BUTTON"));
        Map<Long, SysMenu> existingById = new HashMap<>();
        for (SysMenu b : existingButtons) {
            existingById.put(b.getId(), b);
        }
        Set<Long> retainedIds = new HashSet<>();
        int sort = 1;
        for (MenuSaveDTO.ButtonPermItem item : incoming) {
            if (item == null || !StringUtils.hasText(item.getName()) || !StringUtils.hasText(item.getCode())) {
                continue;
            }
            Long parsedId = parseLongOrNull(item.getId());
            if (parsedId != null && existingById.containsKey(parsedId)) {
                SysMenu btn = existingById.get(parsedId);
                btn.setTitle(item.getName().trim());
                btn.setPermission(item.getCode().trim());
                btn.setStatus(item.getStatus() == null ? 1 : item.getStatus());
                btn.setSortNo(sort++);
                updateById(btn);
                retainedIds.add(parsedId);
            } else {
                SysMenu btn = new SysMenu();
                btn.setParentId(parentMenuId);
                btn.setMenuType("BUTTON");
                btn.setTitle(item.getName().trim());
                btn.setPermission(item.getCode().trim());
                btn.setSortNo(sort++);
                btn.setVisible(1);
                btn.setKeepAlive(0);
                btn.setStatus(item.getStatus() == null ? 1 : item.getStatus());
                save(btn);
                retainedIds.add(btn.getId());
            }
        }
        for (SysMenu oldBtn : existingButtons) {
            if (!retainedIds.contains(oldBtn.getId())) {
                sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, oldBtn.getId()));
                removeById(oldBtn.getId());
            }
        }
    }

    private Long parseLongOrNull(String val) {
        if (!StringUtils.hasText(val)) {
            return null;
        }
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private MenuNodeVO findNodeInTree(Long id) {
        List<MenuNodeVO> tree = listMenuTree();
        MenuNodeVO found = searchNode(tree, id);
        if (found != null) {
            return found;
        }
        // 独立按钮节点
        SysMenu m = getById(id);
        MenuNodeVO vo = new MenuNodeVO();
        vo.setId(m.getId());
        vo.setParentId(m.getParentId() == null || m.getParentId() == 0L ? null : m.getParentId());
        vo.setType(MenuTreeConverter.toFrontendType(m.getMenuType()));
        vo.setTitle(m.getTitle());
        vo.setSort(m.getSortNo());
        vo.setStatus(m.getStatus());
        return vo;
    }

    private MenuNodeVO searchNode(List<MenuNodeVO> nodes, Long id) {
        if (nodes == null) {
            return null;
        }
        for (MenuNodeVO n : nodes) {
            if (id.equals(n.getId())) {
                return n;
            }
            MenuNodeVO child = searchNode(n.getChildren(), id);
            if (child != null) {
                return child;
            }
        }
        return null;
    }
}
