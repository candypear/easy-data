package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.RolePermissionsDTO;
import com.easydata.dto.RoleSaveDTO;
import com.easydata.entity.SysMenu;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysRoleDept;
import com.easydata.entity.SysRoleMenu;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserRole;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysMenuMapper;
import com.easydata.mapper.SysRoleDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysRoleMenuMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserRoleMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysRoleService;
import com.easydata.service.SysUserService;
import com.easydata.vo.RoleVO;
import com.easydata.vo.UserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 角色与数据权限服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    private static final Set<String> VALID_DATA_SCOPES = Set.of("all", "dept_and_sub", "dept", "self", "custom");

    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysRoleDeptMapper sysRoleDeptMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserService sysUserService;
    private final SysAuditLogService sysAuditLogService;
    private final AuthSessionCache authSessionCache;

    public SysRoleServiceImpl(SysRoleMenuMapper sysRoleMenuMapper,
                              SysRoleDeptMapper sysRoleDeptMapper,
                              SysUserRoleMapper sysUserRoleMapper,
                              SysMenuMapper sysMenuMapper,
                              SysUserMapper sysUserMapper,
                              SysUserService sysUserService,
                              SysAuditLogService sysAuditLogService,
                              AuthSessionCache authSessionCache) {
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysRoleDeptMapper = sysRoleDeptMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysUserService = sysUserService;
        this.sysAuditLogService = sysAuditLogService;
        this.authSessionCache = authSessionCache;
    }

    @Override
    public IPage<RoleVO> pageRoles(Page<RoleVO> page, String keyword, Integer status) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysRole::getName, kw).or().like(SysRole::getCode, kw));
        }
        if (status != null) {
            wrapper.eq(SysRole::getStatus, status);
        }
        wrapper.orderByAsc(SysRole::getSortNo).orderByAsc(SysRole::getId);

        Page<SysRole> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<SysRole> result = page(entityPage, wrapper);

        Page<RoleVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleRoleVOs(result.getRecords()));
        return voPage;
    }

    @Override
    public RoleVO getRoleDetail(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        return assembleRoleVOs(Collections.singletonList(role)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoleVO saveRole(RoleSaveDTO dto) {
        String code = dto.getCode().trim();
        boolean exists = count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, code)) > 0;
        if (exists) {
            throw new BusinessException("角色编码已存在：" + code);
        }
        String scope = StringUtils.hasText(dto.getDataScope()) ? dto.getDataScope().trim().toLowerCase() : "self";
        if (!VALID_DATA_SCOPES.contains(scope)) {
            throw new BusinessException("非法的数据权限范围：" + scope);
        }

        SysRole role = new SysRole();
        role.setCode(code);
        role.setName(dto.getName().trim());
        role.setDataScope(scope);
        role.setSortNo(dto.getSort() == null ? 0 : dto.getSort());
        role.setIsBuiltin(0);
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        role.setRemark(dto.getRemark());
        save(role);

        sysAuditLogService.record("ROLE", "CREATE", "ROLE", String.valueOf(role.getId()),
                Map.of("code", code, "name", role.getName()), "SUCCESS", null);
        return getRoleDetail(role.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoleVO updateRole(Long id, RoleSaveDTO dto) {
        SysRole existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        String newCode = dto.getCode().trim();
        if (!existing.getCode().equals(newCode)) {
            if (Integer.valueOf(1).equals(existing.getIsBuiltin())) {
                throw new BusinessException("内置角色编码禁止修改");
            }
            boolean dup = count(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getCode, newCode)
                    .ne(SysRole::getId, id)) > 0;
            if (dup) {
                throw new BusinessException("角色编码已存在：" + newCode);
            }
            existing.setCode(newCode);
        }
        if ("SUPER_ADMIN".equalsIgnoreCase(existing.getCode()) && Integer.valueOf(0).equals(dto.getStatus())) {
            throw new BusinessException("超级管理员角色禁止停用");
        }
        existing.setName(dto.getName().trim());
        if (dto.getSort() != null) {
            existing.setSortNo(dto.getSort());
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (StringUtils.hasText(dto.getDataScope())) {
            String scope = dto.getDataScope().trim().toLowerCase();
            if (!VALID_DATA_SCOPES.contains(scope)) {
                throw new BusinessException("非法的数据权限范围：" + scope);
            }
            existing.setDataScope(scope);
        }
        existing.setRemark(dto.getRemark());
        updateById(existing);
        authSessionCache.evictAllUsers();

        sysAuditLogService.record("ROLE", "UPDATE", "ROLE", String.valueOf(id),
                Map.of("code", existing.getCode(), "name", existing.getName()), "SUCCESS", null);
        return getRoleDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeRole(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            return;
        }
        if (Integer.valueOf(1).equals(role.getIsBuiltin())) {
            throw new BusinessException("内置角色禁止删除：" + role.getName());
        }
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        sysRoleDeptMapper.delete(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getRoleId, id));
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        removeById(id);
        authSessionCache.evictAllUsers();
        sysAuditLogService.record("ROLE", "DELETE", "ROLE", String.valueOf(id),
                Map.of("code", role.getCode(), "name", role.getName()), "SUCCESS", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeRolesBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            removeRole(id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoleVO saveRolePermissions(Long id, RolePermissionsDTO dto) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        String scope = dto.getDataScope().trim().toLowerCase();
        if (!VALID_DATA_SCOPES.contains(scope)) {
            throw new BusinessException("非法的数据权限范围：" + scope);
        }
        role.setDataScope(scope);
        updateById(role);

        // 合并菜单ID与按钮权限码对应的 sys_menu.id
        Set<Long> finalMenuIds = new LinkedHashSet<>();
        if (dto.getMenuIds() != null) {
            for (Long menuId : dto.getMenuIds()) {
                if (menuId != null) {
                    finalMenuIds.add(menuId);
                }
            }
        }
        if (dto.getPermissionCodes() != null && !dto.getPermissionCodes().isEmpty()) {
            List<SysMenu> permMenus = sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                    .eq(SysMenu::getMenuType, "BUTTON")
                    .in(SysMenu::getPermission, dto.getPermissionCodes()));
            for (SysMenu pm : permMenus) {
                finalMenuIds.add(pm.getId());
            }
        }

        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        for (Long menuId : finalMenuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(id);
            rm.setMenuId(menuId);
            sysRoleMenuMapper.insert(rm);
        }

        sysRoleDeptMapper.delete(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getRoleId, id));
        if ("custom".equals(scope) && dto.getCustomDeptIds() != null) {
            Set<Long> uniqueDepts = new LinkedHashSet<>(dto.getCustomDeptIds());
            for (Long deptId : uniqueDepts) {
                if (deptId == null) {
                    continue;
                }
                SysRoleDept rd = new SysRoleDept();
                rd.setRoleId(id);
                rd.setDeptId(deptId);
                sysRoleDeptMapper.insert(rd);
            }
        }

        authSessionCache.evictAllUsers();
        sysAuditLogService.record("ROLE", "SAVE_PERMISSIONS", "ROLE", String.valueOf(id),
                Map.of("dataScope", scope, "menuCount", finalMenuIds.size()), "SUCCESS", null);
        return getRoleDetail(id);
    }

    @Override
    public List<UserVO> listRoleMembers(Long roleId) {
        if (getById(roleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        List<SysUserRole> relations = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, roleId));
        if (relations.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        for (SysUserRole ur : relations) {
            userIds.add(ur.getUserId());
        }
        List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
        return sysUserService.assembleUserVOs(users);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRoleMembers(Long roleId, List<Long> userIds) {
        if (getById(roleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        List<SysUserRole> existing = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, roleId));
        Set<Long> existingUserIds = new LinkedHashSet<>();
        for (SysUserRole ur : existing) {
            existingUserIds.add(ur.getUserId());
        }
        for (Long userId : new LinkedHashSet<>(userIds)) {
            if (userId == null || existingUserIds.contains(userId)) {
                continue;
            }
            SysUserRole ur = new SysUserRole();
            ur.setRoleId(roleId);
            ur.setUserId(userId);
            sysUserRoleMapper.insert(ur);
            authSessionCache.evictUser(userId);
        }
        sysAuditLogService.record("ROLE", "ADD_MEMBERS", "ROLE", String.valueOf(roleId),
                Map.of("userIds", userIds), "SUCCESS", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeRoleMember(Long roleId, Long userId) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, roleId)
                .eq(SysUserRole::getUserId, userId));
        authSessionCache.evictUser(userId);
        sysAuditLogService.record("ROLE", "REMOVE_MEMBER", "ROLE", String.valueOf(roleId),
                Map.of("userId", userId), "SUCCESS", null);
    }

    private List<RoleVO> assembleRoleVOs(List<SysRole> roles) {
        if (roles == null || roles.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> roleIds = new ArrayList<>();
        for (SysRole r : roles) {
            roleIds.add(r.getId());
        }

        // 统计成员人数
        Map<Long, Integer> memberCountMap = new HashMap<>();
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getRoleId, roleIds));
        for (SysUserRole ur : userRoles) {
            memberCountMap.merge(ur.getRoleId(), 1, Integer::sum);
        }

        // 自定义科室
        Map<Long, List<Long>> customDeptMap = new HashMap<>();
        List<SysRoleDept> roleDepts = sysRoleDeptMapper.selectList(
                new LambdaQueryWrapper<SysRoleDept>().in(SysRoleDept::getRoleId, roleIds));
        for (SysRoleDept rd : roleDepts) {
            customDeptMap.computeIfAbsent(rd.getRoleId(), k -> new ArrayList<>()).add(rd.getDeptId());
        }

        // 菜单与按钮权限
        List<SysRoleMenu> roleMenus = sysRoleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds));
        Map<Long, Set<Long>> roleMenuSetMap = new HashMap<>();
        Set<Long> allMenuIds = new LinkedHashSet<>();
        for (SysRoleMenu rm : roleMenus) {
            roleMenuSetMap.computeIfAbsent(rm.getRoleId(), k -> new LinkedHashSet<>()).add(rm.getMenuId());
            allMenuIds.add(rm.getMenuId());
        }
        Map<Long, SysMenu> menuMap = new HashMap<>();
        if (!allMenuIds.isEmpty()) {
            for (SysMenu m : sysMenuMapper.selectBatchIds(allMenuIds)) {
                menuMap.put(m.getId(), m);
            }
        }

        List<RoleVO> result = new ArrayList<>();
        for (SysRole r : roles) {
            RoleVO vo = new RoleVO();
            vo.setId(r.getId());
            vo.setName(r.getName());
            vo.setCode(r.getCode());
            vo.setSort(r.getSortNo() == null ? 0 : r.getSortNo());
            vo.setStatus(r.getStatus());
            vo.setDataScope(r.getDataScope());
            vo.setCustomDeptIds(customDeptMap.getOrDefault(r.getId(), Collections.emptyList()));
            vo.setMemberCount(memberCountMap.getOrDefault(r.getId(), 0));
            boolean isSuper = "SUPER_ADMIN".equalsIgnoreCase(r.getCode());
            vo.setIsSuper(isSuper);
            vo.setIsBuiltIn(Integer.valueOf(1).equals(r.getIsBuiltin()));
            vo.setRemark(r.getRemark());
            vo.setCreateTime(r.getCreateTime());
            vo.setUpdateTime(r.getUpdateTime());

            Set<Long> navMenuIds = new LinkedHashSet<>();
            Set<String> permCodes = new LinkedHashSet<>();
            if (isSuper) {
                permCodes.add("*:*:*");
            }
            for (Long mid : roleMenuSetMap.getOrDefault(r.getId(), Collections.emptySet())) {
                SysMenu m = menuMap.get(mid);
                if (m == null) {
                    continue;
                }
                if ("BUTTON".equalsIgnoreCase(m.getMenuType())) {
                    if (StringUtils.hasText(m.getPermission())) {
                        permCodes.add(m.getPermission());
                    }
                } else {
                    navMenuIds.add(m.getId());
                }
            }
            vo.setMenuIds(new ArrayList<>(navMenuIds));
            vo.setPermissionCodes(new ArrayList<>(permCodes));
            result.add(vo);
        }
        return result;
    }
}
