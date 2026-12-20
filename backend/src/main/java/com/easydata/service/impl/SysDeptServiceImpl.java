package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.DeptSaveDTO;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysUser;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysDeptService;
import com.easydata.vo.DeptVO;
import com.easydata.vo.QuickSearchVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 科室/组织架构服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements SysDeptService {

    private final SysUserMapper sysUserMapper;
    private final SysAuditLogService sysAuditLogService;

    public SysDeptServiceImpl(SysUserMapper sysUserMapper,
                              SysAuditLogService sysAuditLogService) {
        this.sysUserMapper = sysUserMapper;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public List<DeptVO> listAllDepts() {
        List<SysDept> depts = list(new LambdaQueryWrapper<SysDept>()
                .orderByAsc(SysDept::getSortNo)
                .orderByAsc(SysDept::getId));
        return assembleDeptVOs(depts);
    }

    @Override
    public List<QuickSearchVO> quickSearch(String keyword) {
        List<DeptVO> all = listAllDepts();
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        List<QuickSearchVO> results = new ArrayList<>();
        for (DeptVO d : all) {
            if (!kw.isEmpty()
                    && !d.getName().toLowerCase().contains(kw)
                    && !d.getCode().toLowerCase().contains(kw)
                    && !(d.getLeaderName() != null && d.getLeaderName().toLowerCase().contains(kw))) {
                continue;
            }
            QuickSearchVO vo = new QuickSearchVO();
            vo.setId(d.getId());
            vo.setTitle(d.getName());
            String leader = StringUtils.hasText(d.getLeaderName()) ? d.getLeaderName() : "未指定";
            vo.setSubtitle("负责人：" + leader + " · " + d.getCode());
            vo.setPath("/system/dept");
            vo.setQuery(Map.of("keyword", d.getName()));
            results.add(vo);
            if (results.size() >= 6) {
                break;
            }
        }
        return results;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeptVO saveDept(DeptSaveDTO dto) {
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        String ancestors = "0";
        if (parentId > 0L) {
            SysDept parent = getById(parentId);
            if (parent == null) {
                throw new BusinessException("上级科室不存在");
            }
            ancestors = parent.getAncestors() + "," + parent.getId();
        }
        String code = StringUtils.hasText(dto.getCode())
                ? dto.getCode().trim()
                : "DEPT_" + System.currentTimeMillis() % 100000;
        boolean dupCode = count(new LambdaQueryWrapper<SysDept>().eq(SysDept::getCode, code)) > 0;
        if (dupCode) {
            throw new BusinessException("科室编码已存在：" + code);
        }

        SysDept dept = new SysDept();
        dept.setParentId(parentId);
        dept.setAncestors(ancestors);
        dept.setCode(code);
        dept.setName(dto.getName().trim());
        dept.setDeptType(StringUtils.hasText(dto.getDeptType()) ? dto.getDeptType().trim() : "CLINICAL");
        dept.setLeaderId(resolveLeaderId(dto.getLeaderId(), dto.getLeaderName()));
        dept.setPhone(dto.getPhone() == null ? "" : dto.getPhone().trim());
        dept.setSortNo(dto.getSort() == null ? 0 : dto.getSort());
        dept.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        dept.setRemark(dto.getRemark());
        save(dept);

        sysAuditLogService.record("DEPT", "CREATE", "DEPT", String.valueOf(dept.getId()),
                Map.of("code", code, "name", dept.getName()), "SUCCESS", null);
        return findDeptVOById(dept.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeptVO updateDept(Long id, DeptSaveDTO dto) {
        SysDept existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "科室不存在");
        }
        Long newParentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (newParentId.equals(id)) {
            throw new BusinessException("上级科室不能设为自己");
        }
        String oldAncestors = existing.getAncestors();
        String newAncestors = "0";
        if (newParentId > 0L) {
            SysDept newParent = getById(newParentId);
            if (newParent == null) {
                throw new BusinessException("上级科室不存在");
            }
            String childPrefix = oldAncestors + "," + id;
            if (newParent.getAncestors().equals(childPrefix)
                    || newParent.getAncestors().startsWith(childPrefix + ",")) {
                throw new BusinessException("上级科室不能选择当前科室的下级节点");
            }
            newAncestors = newParent.getAncestors() + "," + newParent.getId();
        }
        if (StringUtils.hasText(dto.getCode()) && !existing.getCode().equals(dto.getCode().trim())) {
            String newCode = dto.getCode().trim();
            boolean dup = count(new LambdaQueryWrapper<SysDept>()
                    .eq(SysDept::getCode, newCode)
                    .ne(SysDept::getId, id)) > 0;
            if (dup) {
                throw new BusinessException("科室编码已存在：" + newCode);
            }
            existing.setCode(newCode);
        }

        existing.setParentId(newParentId);
        existing.setAncestors(newAncestors);
        existing.setName(dto.getName().trim());
        if (StringUtils.hasText(dto.getDeptType())) {
            existing.setDeptType(dto.getDeptType().trim());
        }
        if (dto.getLeaderId() != null || dto.getLeaderName() != null) {
            existing.setLeaderId(resolveLeaderId(dto.getLeaderId(), dto.getLeaderName()));
        }
        if (dto.getPhone() != null) {
            existing.setPhone(dto.getPhone().trim());
        }
        if (dto.getSort() != null) {
            existing.setSortNo(dto.getSort());
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        existing.setRemark(dto.getRemark());
        updateById(existing);

        // 级联更新下级科室的 ancestors 路径
        if (!oldAncestors.equals(newAncestors)) {
            String oldPrefix = oldAncestors + "," + id;
            String newPrefix = newAncestors + "," + id;
            List<SysDept> allDepts = list();
            for (SysDept child : allDepts) {
                if (child.getId().equals(id) || child.getAncestors() == null) {
                    continue;
                }
                if (child.getAncestors().equals(oldPrefix) || child.getAncestors().startsWith(oldPrefix + ",")) {
                    child.setAncestors(newPrefix + child.getAncestors().substring(oldPrefix.length()));
                    updateById(child);
                }
            }
        }

        sysAuditLogService.record("DEPT", "UPDATE", "DEPT", String.valueOf(id),
                Map.of("code", existing.getCode(), "name", existing.getName()), "SUCCESS", null);
        return findDeptVOById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDept(Long id) {
        SysDept existing = getById(id);
        if (existing == null) {
            return;
        }
        long childCount = count(new LambdaQueryWrapper<SysDept>().eq(SysDept::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("存在下级科室，请先移除或迁移子节点");
        }
        long userCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeptId, id));
        if (userCount > 0) {
            throw new BusinessException("该科室下仍存在关联人员，请先调离后再删除");
        }
        removeById(id);
        sysAuditLogService.record("DEPT", "DELETE", "DEPT", String.valueOf(id),
                Map.of("code", existing.getCode(), "name", existing.getName()), "SUCCESS", null);
    }

    private Long resolveLeaderId(Long leaderId, String leaderName) {
        if (leaderId != null) {
            return leaderId;
        }
        if (!StringUtils.hasText(leaderName)) {
            return null;
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRealName, leaderName.trim())
                .last("LIMIT 1"));
        return user == null ? null : user.getId();
    }

    private DeptVO findDeptVOById(Long id) {
        for (DeptVO vo : listAllDepts()) {
            if (vo.getId().equals(id)) {
                return vo;
            }
        }
        throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "科室不存在");
    }

    private List<DeptVO> assembleDeptVOs(List<SysDept> depts) {
        if (depts.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> leaderIds = new LinkedHashSet<>();
        for (SysDept d : depts) {
            if (d.getLeaderId() != null) {
                leaderIds.add(d.getLeaderId());
            }
        }
        Map<Long, String> leaderNameMap = new HashMap<>();
        if (!leaderIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(leaderIds)) {
                leaderNameMap.put(u.getId(), u.getRealName());
            }
        }

        // 统计每个科室直属人数并向上汇总到祖级科室
        List<SysUser> allUsers = sysUserMapper.selectList(null);
        Map<Long, Integer> directCountMap = new HashMap<>();
        for (SysUser u : allUsers) {
            if (u.getDeptId() != null) {
                directCountMap.merge(u.getDeptId(), 1, Integer::sum);
            }
        }
        Map<Long, Integer> totalCountMap = new HashMap<>();
        for (SysDept d : depts) {
            int direct = directCountMap.getOrDefault(d.getId(), 0);
            totalCountMap.merge(d.getId(), direct, Integer::sum);
            if (StringUtils.hasText(d.getAncestors())) {
                for (String seg : d.getAncestors().split(",")) {
                    try {
                        long ancId = Long.parseLong(seg.trim());
                        if (ancId > 0) {
                            totalCountMap.merge(ancId, direct, Integer::sum);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        List<DeptVO> result = new ArrayList<>();
        for (SysDept d : depts) {
            DeptVO vo = new DeptVO();
            vo.setId(d.getId());
            vo.setParentId(d.getParentId() == null || d.getParentId() == 0L ? null : d.getParentId());
            vo.setAncestors(d.getAncestors());
            vo.setName(d.getName());
            vo.setCode(d.getCode());
            vo.setLeaderId(d.getLeaderId());
            vo.setLeaderName(d.getLeaderId() == null ? "" : leaderNameMap.getOrDefault(d.getLeaderId(), ""));
            vo.setPhone(d.getPhone() == null ? "" : d.getPhone());
            vo.setSort(d.getSortNo() == null ? 0 : d.getSortNo());
            vo.setStatus(d.getStatus());
            vo.setDeptType(d.getDeptType());
            vo.setMemberCount(totalCountMap.getOrDefault(d.getId(), 0));
            vo.setRemark(d.getRemark());
            vo.setCreateTime(d.getCreateTime());
            vo.setUpdateTime(d.getUpdateTime());
            result.add(vo);
        }
        return result;
    }
}
