package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.UserBatchRolesDTO;
import com.easydata.dto.UserExportDTO;
import com.easydata.dto.UserImportDTO;
import com.easydata.dto.UserSaveDTO;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserRole;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserRoleMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.security.DataScopeService;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysUserService;
import com.easydata.service.SysUserTokenService;
import com.easydata.vo.QuickSearchVO;
import com.easydata.vo.UserImportProgressVO;
import com.easydata.vo.UserVO;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 用户管理服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private static final String DEFAULT_INIT_PASSWORD = "EasyData@2026";
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysDeptMapper sysDeptMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysUserTokenService sysUserTokenService;
    private final SysAuditLogService sysAuditLogService;
    private final AuthSessionCache authSessionCache;
    private final DataScopeService dataScopeService;
    private final PasswordEncoder passwordEncoder;

    private final Cache<String, UserImportProgressVO> importTaskCache = Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(Duration.ofMinutes(30))
            .build();

    public SysUserServiceImpl(SysDeptMapper sysDeptMapper,
                              SysRoleMapper sysRoleMapper,
                              SysUserRoleMapper sysUserRoleMapper,
                              SysUserTokenService sysUserTokenService,
                              SysAuditLogService sysAuditLogService,
                              AuthSessionCache authSessionCache,
                              DataScopeService dataScopeService,
                              PasswordEncoder passwordEncoder) {
        this.sysDeptMapper = sysDeptMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysUserTokenService = sysUserTokenService;
        this.sysAuditLogService = sysAuditLogService;
        this.authSessionCache = authSessionCache;
        this.dataScopeService = dataScopeService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public IPage<UserVO> pageUsers(Page<UserVO> page, Long deptId, String keyword, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = buildUserQueryWrapper(deptId, keyword, status);
        Page<SysUser> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<SysUser> result = page(entityPage, wrapper);

        Page<UserVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleUserVOs(result.getRecords()));
        return voPage;
    }

    @Override
    public UserVO getUserDetail(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return assembleUserVOs(Collections.singletonList(user)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO saveUser(UserSaveDTO dto) {
        String username = dto.getUsername().trim();
        boolean exists = count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)) > 0;
        if (exists) {
            throw new BusinessException("登录账号已存在：" + username);
        }
        if (sysDeptMapper.selectById(dto.getDeptId()) == null) {
            throw new BusinessException("所选科室不存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        String rawPwd = StringUtils.hasText(dto.getPassword()) ? dto.getPassword() : DEFAULT_INIT_PASSWORD;
        user.setPassword(passwordEncoder.encode(rawPwd));
        user.setRealName(dto.getName().trim());
        user.setDeptId(dto.getDeptId());
        user.setPhone(dto.getPhone() == null ? "" : dto.getPhone().trim());
        user.setEmail(dto.getEmail() == null ? "" : dto.getEmail().trim());
        user.setAvatar(dto.getAvatar() == null ? "" : dto.getAvatar().trim());
        user.setTokenVersion(1);
        user.setIsBuiltin(0);
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        user.setRemark(dto.getRemark());
        save(user);

        if (dto.getRoleIds() != null && !dto.getRoleIds().isEmpty()) {
            replaceUserRoles(user.getId(), dto.getRoleIds());
        }

        sysAuditLogService.record("USER", "CREATE", "USER", String.valueOf(user.getId()),
                Map.of("username", username, "deptId", dto.getDeptId()), "SUCCESS", null);
        return getUserDetail(user.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateUser(Long id, UserSaveDTO dto) {
        SysUser existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        if (StringUtils.hasText(dto.getUsername())) {
            String newUsername = dto.getUsername().trim();
            if (!existing.getUsername().equals(newUsername)) {
                if (Integer.valueOf(1).equals(existing.getIsBuiltin())) {
                    throw new BusinessException("内置超级管理员账号名不允许修改");
                }
                boolean dup = count(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, newUsername)
                        .ne(SysUser::getId, id)) > 0;
                if (dup) {
                    throw new BusinessException("登录账号已被占用：" + newUsername);
                }
                existing.setUsername(newUsername);
            }
        }
        Integer nextStatus = dto.getStatus() == null ? existing.getStatus() : dto.getStatus();
        if (Integer.valueOf(1).equals(existing.getIsBuiltin()) && Integer.valueOf(0).equals(nextStatus)) {
            throw new BusinessException("内置超级管理员禁止停用");
        }
        boolean disabling = Integer.valueOf(1).equals(existing.getStatus()) && Integer.valueOf(0).equals(nextStatus);

        if (StringUtils.hasText(dto.getName())) {
            existing.setRealName(dto.getName().trim());
        }
        if (dto.getDeptId() != null) {
            existing.setDeptId(dto.getDeptId());
        }
        if (dto.getPhone() != null) {
            existing.setPhone(dto.getPhone().trim());
        }
        if (dto.getEmail() != null) {
            existing.setEmail(dto.getEmail().trim());
        }
        if (dto.getAvatar() != null) {
            existing.setAvatar(dto.getAvatar().trim());
        }
        existing.setStatus(nextStatus);
        if (dto.getRemark() != null) {
            existing.setRemark(dto.getRemark());
        }
        if (disabling) {
            existing.setTokenVersion((existing.getTokenVersion() == null ? 1 : existing.getTokenVersion()) + 1);
        }
        updateById(existing);

        if (dto.getRoleIds() != null) {
            replaceUserRoles(id, dto.getRoleIds());
        }
        if (disabling) {
            sysUserTokenService.revokeAllUserSessions(id);
        } else {
            authSessionCache.evictUser(id);
        }

        sysAuditLogService.record("USER", "UPDATE", "USER", String.valueOf(id),
                Map.of("username", existing.getUsername(), "status", nextStatus), "SUCCESS", null);
        return getUserDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, String newPassword) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        String rawPwd = StringUtils.hasText(newPassword) ? newPassword : DEFAULT_INIT_PASSWORD;
        int nextVersion = (user.getTokenVersion() == null ? 1 : user.getTokenVersion()) + 1;
        update(new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getPassword, passwordEncoder.encode(rawPwd))
                .set(SysUser::getTokenVersion, nextVersion));
        sysUserTokenService.revokeAllUserSessions(id);
        sysAuditLogService.record("USER", "RESET_PASSWORD", "USER", String.valueOf(id),
                Map.of("username", user.getUsername(), "tokenVersion", nextVersion), "SUCCESS", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeUser(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            return;
        }
        if (Integer.valueOf(1).equals(user.getIsBuiltin())) {
            throw new BusinessException("内置超级管理员账号禁止删除");
        }
        sysUserTokenService.revokeAllUserSessions(id);
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        removeById(id);
        sysAuditLogService.record("USER", "DELETE", "USER", String.valueOf(id),
                Map.of("username", user.getUsername()), "SUCCESS", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeUsersBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            removeUser(id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        SysUser user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        replaceUserRoles(userId, roleIds);
        authSessionCache.evictUser(userId);
        sysAuditLogService.record("USER", "ASSIGN_ROLES", "USER", String.valueOf(userId),
                Map.of("roleIds", roleIds == null ? Collections.emptyList() : roleIds), "SUCCESS", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAssignRoles(UserBatchRolesDTO dto) {
        List<Long> targetRoleIds = dto.getRoleIds() == null ? Collections.emptyList() : dto.getRoleIds();
        boolean appendMode = "append".equalsIgnoreCase(dto.getMode());
        for (Long userId : dto.getUserIds()) {
            SysUser user = getById(userId);
            if (user == null) {
                continue;
            }
            if (appendMode) {
                List<SysUserRole> existing = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
                Set<Long> merged = new LinkedHashSet<>();
                for (SysUserRole ur : existing) {
                    merged.add(ur.getRoleId());
                }
                merged.addAll(targetRoleIds);
                replaceUserRoles(userId, new ArrayList<>(merged));
            } else {
                replaceUserRoles(userId, targetRoleIds);
            }
            authSessionCache.evictUser(userId);
        }
        sysAuditLogService.record("USER", "BATCH_ASSIGN_ROLES", "USER",
                String.valueOf(dto.getUserIds().size()),
                Map.of("mode", dto.getMode(), "userIds", dto.getUserIds(), "roleIds", targetRoleIds),
                "SUCCESS", null);
    }

    @Override
    public byte[] exportUsersExcel(UserExportDTO dto) {
        LambdaQueryWrapper<SysUser> wrapper = buildUserQueryWrapper(
                dto == null ? null : dto.getDeptId(),
                dto == null ? null : dto.getKeyword(),
                dto == null ? null : dto.getStatus());
        List<UserVO> users = assembleUserVOs(list(wrapper));

        List<UserExportDTO.ExportColumnItem> columns = (dto != null && dto.getColumns() != null && !dto.getColumns().isEmpty())
                ? dto.getColumns()
                : defaultExportColumns();

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("用户列表");
            Row header = sheet.createRow(0);
            for (int c = 0; c < columns.size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(columns.get(c).getTitle());
            }
            for (int r = 0; r < users.size(); r++) {
                Row row = sheet.createRow(r + 1);
                UserVO u = users.get(r);
                for (int c = 0; c < columns.size(); c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellValue(resolveUserField(u, columns.get(c).getKey()));
                }
            }
            workbook.write(out);
            workbook.dispose();
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("导出用户 Excel 失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String submitImportTask(UserImportDTO dto) {
        String taskId = "imp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        List<Map<String, String>> rows = dto.getRows();
        boolean overwrite = "overwrite".equalsIgnoreCase(dto.getDuplicateStrategy());

        List<SysDept> allDepts = sysDeptMapper.selectList(null);
        Map<String, Long> deptNameToId = new HashMap<>();
        Long fallbackDeptId = 1L;
        for (SysDept d : allDepts) {
            deptNameToId.put(d.getName(), d.getId());
            if (d.getParentId() != null && d.getParentId() == 0L) {
                fallbackDeptId = d.getId();
            }
        }
        List<SysRole> allRoles = sysRoleMapper.selectList(null);
        Map<String, SysRole> roleByCode = new HashMap<>();
        Map<String, SysRole> roleByName = new HashMap<>();
        SysRole applicantRole = null;
        for (SysRole r : allRoles) {
            if (StringUtils.hasText(r.getCode())) {
                String codeKey = r.getCode().trim().toUpperCase(Locale.ROOT);
                roleByCode.put(codeKey, r);
                if ("APPLICANT".equals(codeKey)) {
                    applicantRole = r;
                }
            }
            if (StringUtils.hasText(r.getName())) {
                roleByName.put(r.getName().trim(), r);
            }
        }

        int successCount = 0;
        int failCount = 0;
        List<UserImportProgressVO.ImportLogEntry> logs = new ArrayList<>();
        List<Map<String, String>> failedRows = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            String username = trimOrEmpty(row.get("username"));
            String name = trimOrEmpty(row.get("name"));
            String phone = trimOrEmpty(row.get("phone"));
            String email = trimOrEmpty(row.get("email"));
            String deptName = trimOrEmpty(row.get("deptName"));
            String roleCodeRaw = trimOrEmpty(row.get("roleCode"));

            if (!StringUtils.hasText(username) && StringUtils.hasText(phone)) {
                username = "u_" + phone;
            }
            if (!StringUtils.hasText(username) || !StringUtils.hasText(name)) {
                failCount++;
                logs.add(makeImportLog(i, "error", "第 " + (i + 2) + " 行失败：账号与姓名不能为空"));
                Map<String, String> failed = new LinkedHashMap<>(row);
                failed.put("errorReason", "账号与姓名不能为空");
                failedRows.add(failed);
                continue;
            }
            if (!username.matches("^[a-zA-Z0-9._@-]{2,64}$")) {
                failCount++;
                logs.add(makeImportLog(i, "error", "第 " + (i + 2) + " 行 [" + name + "] 失败：登录账号格式不合法（需为 2~64 位字母、数字或 . _ - @）"));
                Map<String, String> failed = new LinkedHashMap<>(row);
                failed.put("errorReason", "登录账号格式不合法");
                failedRows.add(failed);
                continue;
            }

            List<Long> resolvedRoleIds = null;
            if (StringUtils.hasText(roleCodeRaw)) {
                Set<Long> roleIdSet = new LinkedHashSet<>();
                String roleError = null;
                for (String token : roleCodeRaw.split("[,，;；/]+")) {
                    String t = token.trim();
                    if (t.isEmpty()) {
                        continue;
                    }
                    SysRole matched = roleByCode.get(t.toUpperCase(Locale.ROOT));
                    if (matched == null) {
                        matched = roleByName.get(t);
                    }
                    if (matched == null) {
                        roleError = "角色编码不存在：" + t;
                        break;
                    }
                    if (Integer.valueOf(0).equals(matched.getStatus())) {
                        roleError = "角色已停用：" + t;
                        break;
                    }
                    roleIdSet.add(matched.getId());
                }
                if (roleError != null) {
                    failCount++;
                    logs.add(makeImportLog(i, "error", "第 " + (i + 2) + " 行 [" + name + "] 失败：" + roleError));
                    Map<String, String> failed = new LinkedHashMap<>(row);
                    failed.put("errorReason", roleError);
                    failedRows.add(failed);
                    continue;
                }
                if (!roleIdSet.isEmpty()) {
                    resolvedRoleIds = new ArrayList<>(roleIdSet);
                }
            }

            SysUser existing = getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
            Long targetDeptId = deptNameToId.getOrDefault(deptName, fallbackDeptId);
            if (existing != null) {
                if (!overwrite) {
                    failCount++;
                    logs.add(makeImportLog(i, "error", "第 " + (i + 2) + " 行 [" + name + "] 跳过：账号 " + username + " 已存在"));
                    Map<String, String> failed = new LinkedHashMap<>(row);
                    failed.put("errorReason", "账号已存在");
                    failedRows.add(failed);
                    continue;
                }
                existing.setRealName(name);
                if (StringUtils.hasText(phone)) {
                    existing.setPhone(phone);
                }
                if (StringUtils.hasText(email)) {
                    existing.setEmail(email);
                }
                existing.setDeptId(targetDeptId);
                updateById(existing);
                if (resolvedRoleIds != null) {
                    replaceUserRoles(existing.getId(), resolvedRoleIds);
                }
                authSessionCache.evictUser(existing.getId());
                successCount++;
                logs.add(makeImportLog(i, "success", "第 " + (i + 2) + " 行 [" + name + "] 覆盖更新成功"));
            } else {
                SysUser created = new SysUser();
                created.setUsername(username);
                created.setPassword(passwordEncoder.encode(DEFAULT_INIT_PASSWORD));
                created.setRealName(name);
                created.setDeptId(targetDeptId);
                created.setPhone(phone);
                created.setEmail(email);
                created.setAvatar("");
                created.setTokenVersion(1);
                created.setIsBuiltin(0);
                created.setStatus(1);
                save(created);
                if (resolvedRoleIds != null) {
                    replaceUserRoles(created.getId(), resolvedRoleIds);
                } else if (applicantRole != null) {
                    replaceUserRoles(created.getId(), Collections.singletonList(applicantRole.getId()));
                }
                successCount++;
                logs.add(makeImportLog(i, "success", "第 " + (i + 2) + " 行 [" + name + "] 导入成功"));
            }
        }

        UserImportProgressVO progress = new UserImportProgressVO();
        progress.setTaskId(taskId);
        progress.setStatus("completed");
        progress.setTotal(rows.size());
        progress.setProcessed(rows.size());
        progress.setSuccessCount(successCount);
        progress.setFailCount(failCount);
        progress.setPercent(100);
        progress.setLogs(logs);
        progress.setFailedRows(failedRows);
        importTaskCache.put(taskId, progress);

        sysAuditLogService.record("USER", "IMPORT", "USER", taskId,
                Map.of("total", rows.size(), "success", successCount, "fail", failCount), "SUCCESS", null);
        return taskId;
    }

    @Override
    public UserImportProgressVO getImportProgress(String taskId) {
        UserImportProgressVO progress = importTaskCache.getIfPresent(taskId);
        if (progress == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "导入任务不存在或已过期");
        }
        return progress;
    }

    @Override
    public List<QuickSearchVO> quickSearch(String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getRealName, kw)
                    .or().like(SysUser::getUsername, kw)
                    .or().like(SysUser::getPhone, kw));
        }
        wrapper.orderByAsc(SysUser::getId).last("LIMIT 8");
        List<UserVO> users = assembleUserVOs(list(wrapper));
        List<QuickSearchVO> results = new ArrayList<>();
        for (UserVO u : users) {
            QuickSearchVO vo = new QuickSearchVO();
            vo.setId(u.getId());
            String maskedPhone = maskPhone(u.getPhone());
            vo.setTitle(StringUtils.hasText(maskedPhone) ? u.getName() + " · " + maskedPhone : u.getName());
            String roleStr = u.getRoleNames() == null || u.getRoleNames().isEmpty()
                    ? "未分配角色" : String.join(" / ", u.getRoleNames());
            vo.setSubtitle((u.getDeptName() == null ? "" : u.getDeptName()) + " · " + roleStr);
            vo.setAvatar(u.getName());
            vo.setPath("/system/user");
            vo.setQuery(Map.of("keyword", u.getName()));
            results.add(vo);
        }
        return results;
    }

    @Override
    public List<UserVO> assembleUserVOs(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        Set<Long> deptIds = new LinkedHashSet<>();
        for (SysUser u : users) {
            userIds.add(u.getId());
            if (u.getDeptId() != null) {
                deptIds.add(u.getDeptId());
            }
        }
        Map<Long, String> deptMap = new HashMap<>();
        if (!deptIds.isEmpty()) {
            for (SysDept d : sysDeptMapper.selectBatchIds(deptIds)) {
                deptMap.put(d.getId(), d.getName());
            }
        }
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds));
        Set<Long> roleIds = new LinkedHashSet<>();
        Map<Long, List<Long>> userRoleIdsMap = new HashMap<>();
        for (SysUserRole ur : userRoles) {
            roleIds.add(ur.getRoleId());
            userRoleIdsMap.computeIfAbsent(ur.getUserId(), k -> new ArrayList<>()).add(ur.getRoleId());
        }
        Map<Long, SysRole> roleMap = new HashMap<>();
        if (!roleIds.isEmpty()) {
            for (SysRole r : sysRoleMapper.selectBatchIds(roleIds)) {
                roleMap.put(r.getId(), r);
            }
        }

        List<UserVO> result = new ArrayList<>();
        for (SysUser u : users) {
            UserVO vo = new UserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setName(u.getRealName());
            vo.setPhone(u.getPhone() == null ? "" : u.getPhone());
            vo.setEmail(u.getEmail() == null ? "" : u.getEmail());
            vo.setAvatar(u.getAvatar() == null ? "" : u.getAvatar());
            vo.setDeptId(u.getDeptId());
            vo.setDeptName(deptMap.getOrDefault(u.getDeptId(), ""));
            List<Long> rIds = userRoleIdsMap.getOrDefault(u.getId(), Collections.emptyList());
            List<Long> validRoleIds = new ArrayList<>();
            List<String> validRoleNames = new ArrayList<>();
            for (Long rid : rIds) {
                SysRole r = roleMap.get(rid);
                if (r != null) {
                    validRoleIds.add(r.getId());
                    validRoleNames.add(r.getName());
                }
            }
            vo.setRoleIds(validRoleIds);
            vo.setRoleNames(validRoleNames);
            vo.setStatus(u.getStatus());
            vo.setIsBuiltIn(Integer.valueOf(1).equals(u.getIsBuiltin()));
            vo.setCreateTime(u.getCreateTime());
            vo.setUpdateTime(u.getUpdateTime());
            vo.setRemark(u.getRemark());
            result.add(vo);
        }
        return result;
    }

    private LambdaQueryWrapper<SysUser> buildUserQueryWrapper(Long deptId, String keyword, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (deptId != null) {
            Set<Long> deptScope = dataScopeService.resolveDeptAndDescendantIds(deptId);
            wrapper.in(SysUser::getDeptId, deptScope);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getRealName, kw)
                    .or().like(SysUser::getUsername, kw)
                    .or().like(SysUser::getPhone, kw)
                    .or().like(SysUser::getEmail, kw));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getCreateTime).orderByDesc(SysUser::getId);
        return wrapper;
    }

    private void replaceUserRoles(Long userId, List<Long> roleIds) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(roleIds);
        for (Long roleId : uniqueIds) {
            if (roleId == null) {
                continue;
            }
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            sysUserRoleMapper.insert(ur);
        }
    }

    private List<UserExportDTO.ExportColumnItem> defaultExportColumns() {
        List<UserExportDTO.ExportColumnItem> cols = new ArrayList<>();
        cols.add(col("username", "登录账号"));
        cols.add(col("name", "用户姓名"));
        cols.add(col("deptName", "所属科室"));
        cols.add(col("phone", "手机号码"));
        cols.add(col("email", "电子邮箱"));
        cols.add(col("roleNames", "角色"));
        cols.add(col("status", "状态"));
        cols.add(col("createTime", "创建时间"));
        return cols;
    }

    private UserExportDTO.ExportColumnItem col(String key, String title) {
        UserExportDTO.ExportColumnItem item = new UserExportDTO.ExportColumnItem();
        item.setKey(key);
        item.setTitle(title);
        return item;
    }

    private String resolveUserField(UserVO u, String key) {
        if (key == null) {
            return "";
        }
        return switch (key) {
            case "username" -> safeStr(u.getUsername());
            case "name" -> safeStr(u.getName());
            case "phone" -> safeStr(u.getPhone());
            case "email" -> safeStr(u.getEmail());
            case "deptName" -> safeStr(u.getDeptName());
            case "roleNames" -> u.getRoleNames() == null ? "" : String.join(" / ", u.getRoleNames());
            case "status" -> Integer.valueOf(1).equals(u.getStatus()) ? "正常" : "停用";
            case "createTime" -> u.getCreateTime() == null ? "" : u.getCreateTime().format(DT_FMT);
            case "remark" -> safeStr(u.getRemark());
            default -> "";
        };
    }

    private String safeStr(String s) {
        return s == null ? "" : s;
    }

    private String trimOrEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone) || phone.length() < 7) {
            return phone == null ? "" : phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private UserImportProgressVO.ImportLogEntry makeImportLog(int idx, String level, String message) {
        UserImportProgressVO.ImportLogEntry entry = new UserImportProgressVO.ImportLogEntry();
        entry.setId("log-" + idx);
        entry.setLevel(level);
        entry.setMessage(message);
        entry.setTime("刚刚");
        return entry;
    }
}
