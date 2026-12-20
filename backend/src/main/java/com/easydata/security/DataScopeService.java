package com.easydata.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysRoleDept;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysRoleDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 5 档行级数据权限解析服务（all / dept_and_sub / dept / self / custom）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DataScopeService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRoleDeptMapper sysRoleDeptMapper;
    private final SysDeptMapper sysDeptMapper;

    public DataScopeService(SysRoleMapper sysRoleMapper,
                            SysRoleDeptMapper sysRoleDeptMapper,
                            SysDeptMapper sysDeptMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleDeptMapper = sysRoleDeptMapper;
        this.sysDeptMapper = sysDeptMapper;
    }

    /**
     * 解析指定用户的综合行级数据范围（多角色取并集最大范围）
     *
     * @param loginUser 当前登录用户
     * @return 解析后的数据权限范围
     */
    public DataScope resolve(LoginUser loginUser) {
        if (loginUser == null) {
            return DataScope.selfOnly(null);
        }
        if (loginUser.isSuperAdmin()) {
            return DataScope.all();
        }
        List<SysRole> roles = sysRoleMapper.selectActiveRolesByUserId(loginUser.getUserId());
        if (roles.isEmpty()) {
            return DataScope.selfOnly(loginUser.getUserId());
        }
        Set<Long> allowedDeptIds = new LinkedHashSet<>();
        boolean includeSelf = true;
        for (SysRole role : roles) {
            String scope = role.getDataScope() == null ? "self" : role.getDataScope().toLowerCase();
            switch (scope) {
                case "all":
                    return DataScope.all();
                case "dept_and_sub":
                    if (loginUser.getDeptId() != null) {
                        allowedDeptIds.addAll(resolveDeptAndDescendantIds(loginUser.getDeptId()));
                    }
                    break;
                case "dept":
                    if (loginUser.getDeptId() != null) {
                        allowedDeptIds.add(loginUser.getDeptId());
                    }
                    break;
                case "custom":
                    List<SysRoleDept> customDepts = sysRoleDeptMapper.selectList(
                            new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getRoleId, role.getId()));
                    for (SysRoleDept rd : customDepts) {
                        if (rd.getDeptId() != null) {
                            allowedDeptIds.add(rd.getDeptId());
                        }
                    }
                    break;
                default:
                    includeSelf = true;
                    break;
            }
        }
        if (allowedDeptIds.isEmpty()) {
            return DataScope.selfOnly(loginUser.getUserId());
        }
        return new DataScope(false, allowedDeptIds, includeSelf ? loginUser.getUserId() : null);
    }

    /**
     * 获取指定科室及所有下级子科室ID集合
     *
     * @param rootDeptId 起始科室ID
     * @return 科室ID集合（含自身）
     */
    public Set<Long> resolveDeptAndDescendantIds(Long rootDeptId) {
        Set<Long> result = new LinkedHashSet<>();
        if (rootDeptId == null) {
            return result;
        }
        result.add(rootDeptId);
        List<SysDept> allDepts = sysDeptMapper.selectList(null);
        String token = "," + rootDeptId + ",";
        String suffix = "," + rootDeptId;
        for (SysDept dept : allDepts) {
            String ancestors = dept.getAncestors();
            if (ancestors == null) {
                continue;
            }
            if (ancestors.equals(String.valueOf(rootDeptId))
                    || ancestors.endsWith(suffix)
                    || ancestors.contains(token)) {
                result.add(dept.getId());
            }
        }
        return result;
    }

    /**
     * 解析后的数据范围值对象
     */
    public static class DataScope {

        private final boolean all;
        private final Set<Long> allowedDeptIds;
        private final Long selfUserId;

        public DataScope(boolean all, Set<Long> allowedDeptIds, Long selfUserId) {
            this.all = all;
            this.allowedDeptIds = allowedDeptIds == null ? Collections.emptySet() : Collections.unmodifiableSet(allowedDeptIds);
            this.selfUserId = selfUserId;
        }

        public static DataScope all() {
            return new DataScope(true, Collections.emptySet(), null);
        }

        public static DataScope selfOnly(Long userId) {
            return new DataScope(false, Collections.emptySet(), userId);
        }

        public boolean isAll() {
            return all;
        }

        public Set<Long> getAllowedDeptIds() {
            return allowedDeptIds;
        }

        public Long getSelfUserId() {
            return selfUserId;
        }

        /**
         * 判断是否允许访问目标记录（按创建/申请人ID与所属科室ID）
         *
         * @param ownerUserId 归属用户ID
         * @param ownerDeptId 归属科室ID
         * @return 是否可见
         */
        public boolean canAccess(Long ownerUserId, Long ownerDeptId) {
            if (all) {
                return true;
            }
            if (selfUserId != null && selfUserId.equals(ownerUserId)) {
                return true;
            }
            return ownerDeptId != null && allowedDeptIds.contains(ownerDeptId);
        }
    }
}
