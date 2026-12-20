package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.crypto.AesGcmCryptoService;
import com.easydata.datasource.DatasourcePoolManager;
import com.easydata.dto.DatasourceGrantsSaveDTO;
import com.easydata.dto.DatasourceSaveDTO;
import com.easydata.dto.DatasourceTestDraftDTO;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsDatasourceGrant;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserRole;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsDatasourceGrantMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserRoleMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DsDatasourceService;
import com.easydata.service.SysAuditLogService;
import com.easydata.vo.DatasourceGrantVO;
import com.easydata.vo.DatasourceTestVO;
import com.easydata.vo.DatasourceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据源配置与授权服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DsDatasourceServiceImpl extends ServiceImpl<DsDatasourceMapper, DsDatasource> implements DsDatasourceService {

    private static final Set<String> VALID_GRANT_TYPES = Set.of("ROLE", "DEPT", "USER");

    private final DsJdbcDriverMapper dsJdbcDriverMapper;
    private final DsDatasourceGrantMapper dsDatasourceGrantMapper;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysDeptMapper sysDeptMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final AesGcmCryptoService cryptoService;
    private final DatasourcePoolManager poolManager;
    private final SysAuditLogService sysAuditLogService;

    public DsDatasourceServiceImpl(DsJdbcDriverMapper dsJdbcDriverMapper,
                                   DsDatasourceGrantMapper dsDatasourceGrantMapper,
                                   SysUserMapper sysUserMapper,
                                   SysRoleMapper sysRoleMapper,
                                   SysDeptMapper sysDeptMapper,
                                   SysUserRoleMapper sysUserRoleMapper,
                                   AesGcmCryptoService cryptoService,
                                   DatasourcePoolManager poolManager,
                                   SysAuditLogService sysAuditLogService) {
        this.dsJdbcDriverMapper = dsJdbcDriverMapper;
        this.dsDatasourceGrantMapper = dsDatasourceGrantMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.cryptoService = cryptoService;
        this.poolManager = poolManager;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public IPage<DatasourceVO> pageDatasources(Page<DatasourceVO> page,
                                               String keyword,
                                               String envTag,
                                               String dbType,
                                               Integer status) {
        LambdaQueryWrapper<DsDatasource> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DsDatasource::getName, kw)
                    .or().like(DsDatasource::getCode, kw)
                    .or().like(DsDatasource::getHost, kw)
                    .or().like(DsDatasource::getDatabaseOrNs, kw));
        }
        if (StringUtils.hasText(envTag)) {
            wrapper.eq(DsDatasource::getEnvTag, envTag.trim().toUpperCase());
        }
        if (status != null) {
            wrapper.eq(DsDatasource::getStatus, status);
        }
        if (StringUtils.hasText(dbType)) {
            List<DsJdbcDriver> matchedDrivers = dsJdbcDriverMapper.selectList(
                    new LambdaQueryWrapper<DsJdbcDriver>().eq(DsJdbcDriver::getDbType, dbType.trim().toUpperCase()));
            if (matchedDrivers.isEmpty()) {
                return new Page<>(page.getCurrent(), page.getSize(), 0);
            }
            List<Long> driverIds = new ArrayList<>();
            for (DsJdbcDriver d : matchedDrivers) {
                driverIds.add(d.getId());
            }
            wrapper.in(DsDatasource::getDriverId, driverIds);
        }
        wrapper.orderByDesc(DsDatasource::getCreateTime).orderByDesc(DsDatasource::getId);

        Page<DsDatasource> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<DsDatasource> result = page(entityPage, wrapper);

        Page<DatasourceVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleVOs(result.getRecords()));
        return voPage;
    }

    @Override
    public List<DatasourceVO> listAvailableDatasources(String scene) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        List<DsDatasource> enabledList = list(new LambdaQueryWrapper<DsDatasource>()
                .eq(DsDatasource::getStatus, 1)
                .orderByAsc(DsDatasource::getId));
        if (enabledList.isEmpty()) {
            return new ArrayList<>();
        }
        if (loginUser.isSuperAdmin()) {
            return assembleVOs(enabledList);
        }
        Set<Long> allowedIds = resolveAuthorizedDatasourceIds(loginUser, scene);
        List<DsDatasource> filtered = new ArrayList<>();
        for (DsDatasource ds : enabledList) {
            if (allowedIds.contains(ds.getId()) || loginUser.getUserId().equals(ds.getOwnerUserId())) {
                filtered.add(ds);
            }
        }
        return assembleVOs(filtered);
    }

    @Override
    public DatasourceVO getDatasourceDetail(Long id) {
        DsDatasource ds = getById(id);
        if (ds == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        return assembleVOs(Collections.singletonList(ds)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DatasourceVO saveDatasource(DatasourceSaveDTO dto) {
        String code = dto.getCode().trim();
        if (count(new LambdaQueryWrapper<DsDatasource>().eq(DsDatasource::getCode, code)) > 0) {
            throw new BusinessException("数据源编码已存在：" + code);
        }
        DsJdbcDriver driver = requireDriver(dto.getDriverId());
        if (!StringUtils.hasText(dto.getPassword())) {
            throw new BusinessException("新增数据源时密码不能为空");
        }

        String jdbcUrl = resolveJdbcUrl(dto.getJdbcUrl(), driver.getUrlTemplate(),
                dto.getHost().trim(), dto.getPort(), dto.getDatabaseOrNs().trim());

        DsDatasource entity = new DsDatasource();
        entity.setName(dto.getName().trim());
        entity.setCode(code);
        entity.setEnvTag(StringUtils.hasText(dto.getEnvTag()) ? dto.getEnvTag().trim().toUpperCase() : "REPORT");
        entity.setDriverId(driver.getId());
        entity.setHost(dto.getHost().trim());
        entity.setPort(dto.getPort());
        entity.setDatabaseOrNs(dto.getDatabaseOrNs().trim());
        entity.setJdbcUrl(jdbcUrl);
        entity.setUsername(dto.getUsername().trim());
        entity.setPasswordCipher(cryptoService.encrypt(dto.getPassword()));
        entity.setExtParamsJson(dto.getExtParamsJson());
        entity.setMaxPoolSize(dto.getMaxPoolSize() == null ? 5 : dto.getMaxPoolSize());
        entity.setQueryTimeoutSec(dto.getQueryTimeoutSec() == null ? 60 : dto.getQueryTimeoutSec());
        entity.setMaxPreviewRows(dto.getMaxPreviewRows() == null ? 1000 : dto.getMaxPreviewRows());
        entity.setMaxExportRows(dto.getMaxExportRows() == null ? 500000 : dto.getMaxExportRows());
        entity.setMetaSyncMode(StringUtils.hasText(dto.getMetaSyncMode()) ? dto.getMetaSyncMode().trim().toUpperCase() : "LAZY_INDEX");
        entity.setMetaFilterJson(dto.getMetaFilterJson());
        entity.setOwnerUserId(dto.getOwnerUserId());
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        entity.setRemark(dto.getRemark());
        save(entity);

        sysAuditLogService.record("DATASOURCE", "CREATE", "DATASOURCE", String.valueOf(entity.getId()),
                Map.of("code", code, "name", entity.getName(), "dbType", driver.getDbType(), "host", entity.getHost()),
                "SUCCESS", null);
        return getDatasourceDetail(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DatasourceVO updateDatasource(Long id, DatasourceSaveDTO dto) {
        DsDatasource existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        if (StringUtils.hasText(dto.getCode()) && !existing.getCode().equals(dto.getCode().trim())) {
            String newCode = dto.getCode().trim();
            boolean dup = count(new LambdaQueryWrapper<DsDatasource>()
                    .eq(DsDatasource::getCode, newCode)
                    .ne(DsDatasource::getId, id)) > 0;
            if (dup) {
                throw new BusinessException("数据源编码已存在：" + newCode);
            }
            existing.setCode(newCode);
        }
        if (StringUtils.hasText(dto.getName())) {
            existing.setName(dto.getName().trim());
        }
        if (StringUtils.hasText(dto.getEnvTag())) {
            existing.setEnvTag(dto.getEnvTag().trim().toUpperCase());
        }
        Long targetDriverId = dto.getDriverId() != null ? dto.getDriverId() : existing.getDriverId();
        DsJdbcDriver driver = requireDriver(targetDriverId);
        existing.setDriverId(driver.getId());

        if (StringUtils.hasText(dto.getHost())) {
            existing.setHost(dto.getHost().trim());
        }
        if (dto.getPort() != null) {
            existing.setPort(dto.getPort());
        }
        if (StringUtils.hasText(dto.getDatabaseOrNs())) {
            existing.setDatabaseOrNs(dto.getDatabaseOrNs().trim());
        }
        if (StringUtils.hasText(dto.getJdbcUrl())) {
            existing.setJdbcUrl(dto.getJdbcUrl().trim());
        } else if (dto.getHost() != null || dto.getPort() != null || dto.getDatabaseOrNs() != null || dto.getDriverId() != null) {
            existing.setJdbcUrl(resolveJdbcUrl(null, driver.getUrlTemplate(),
                    existing.getHost(), existing.getPort(), existing.getDatabaseOrNs()));
        }
        if (StringUtils.hasText(dto.getUsername())) {
            existing.setUsername(dto.getUsername().trim());
        }
        // 密码留空表示不修改，避免覆盖原密文
        boolean passwordChanged = StringUtils.hasText(dto.getPassword());
        if (passwordChanged) {
            existing.setPasswordCipher(cryptoService.encrypt(dto.getPassword()));
        }
        if (dto.getExtParamsJson() != null) {
            existing.setExtParamsJson(dto.getExtParamsJson());
        }
        if (dto.getMaxPoolSize() != null) {
            existing.setMaxPoolSize(dto.getMaxPoolSize());
        }
        if (dto.getQueryTimeoutSec() != null) {
            existing.setQueryTimeoutSec(dto.getQueryTimeoutSec());
        }
        if (dto.getMaxPreviewRows() != null) {
            existing.setMaxPreviewRows(dto.getMaxPreviewRows());
        }
        if (dto.getMaxExportRows() != null) {
            existing.setMaxExportRows(dto.getMaxExportRows());
        }
        if (StringUtils.hasText(dto.getMetaSyncMode())) {
            existing.setMetaSyncMode(dto.getMetaSyncMode().trim().toUpperCase());
        }
        if (dto.getMetaFilterJson() != null) {
            existing.setMetaFilterJson(dto.getMetaFilterJson());
        }
        if (dto.getOwnerUserId() != null) {
            existing.setOwnerUserId(dto.getOwnerUserId());
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (dto.getRemark() != null) {
            existing.setRemark(dto.getRemark());
        }

        updateById(existing);
        poolManager.evictPool(id);

        sysAuditLogService.record("DATASOURCE", "UPDATE", "DATASOURCE", String.valueOf(id),
                Map.of("code", existing.getCode(), "passwordChanged", passwordChanged, "status", existing.getStatus()),
                "SUCCESS", null);
        return getDatasourceDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDatasource(Long id) {
        DsDatasource existing = getById(id);
        if (existing == null) {
            return;
        }
        poolManager.evictPool(id);
        dsDatasourceGrantMapper.delete(new LambdaQueryWrapper<DsDatasourceGrant>().eq(DsDatasourceGrant::getDatasourceId, id));
        removeById(id);
        sysAuditLogService.record("DATASOURCE", "DELETE", "DATASOURCE", String.valueOf(id),
                Map.of("code", existing.getCode(), "name", existing.getName()), "SUCCESS", null);
    }

    @Override
    public DatasourceTestVO testSavedDatasource(Long id) {
        DsDatasource ds = getById(id);
        if (ds == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        DsJdbcDriver driver = requireDriver(ds.getDriverId());
        String plainPwd = cryptoService.decrypt(ds.getPasswordCipher());
        DatasourcePoolManager.TestConnectionResult res = poolManager.testDirectConnection(
                driver, ds.getJdbcUrl(), ds.getUsername(), plainPwd, ds.getExtParamsJson());
        return new DatasourceTestVO(res.isOk(), res.getLatencyMs(), res.getDbVersion(), res.getMessage());
    }

    @Override
    public DatasourceTestVO testDraftDatasource(DatasourceTestDraftDTO dto) {
        DsJdbcDriver driver = requireDriver(dto.getDriverId());
        String plainPwd = dto.getPassword();
        if (!StringUtils.hasText(plainPwd) && dto.getId() != null) {
            DsDatasource saved = getById(dto.getId());
            if (saved != null) {
                plainPwd = cryptoService.decrypt(saved.getPasswordCipher());
            }
        }
        String jdbcUrl = resolveJdbcUrl(dto.getJdbcUrl(), driver.getUrlTemplate(),
                dto.getHost() == null ? "127.0.0.1" : dto.getHost().trim(),
                dto.getPort() == null ? driver.getDefaultPort() : dto.getPort(),
                dto.getDatabaseOrNs() == null ? "" : dto.getDatabaseOrNs().trim());
        DatasourcePoolManager.TestConnectionResult res = poolManager.testDirectConnection(
                driver, jdbcUrl, dto.getUsername().trim(), plainPwd == null ? "" : plainPwd, dto.getExtParamsJson());
        return new DatasourceTestVO(res.isOk(), res.getLatencyMs(), res.getDbVersion(), res.getMessage());
    }

    @Override
    public List<DatasourceGrantVO> listGrants(Long datasourceId) {
        if (getById(datasourceId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        List<DsDatasourceGrant> grants = dsDatasourceGrantMapper.selectList(
                new LambdaQueryWrapper<DsDatasourceGrant>().eq(DsDatasourceGrant::getDatasourceId, datasourceId));
        if (grants.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> roleIds = new HashSet<>();
        Set<Long> deptIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (DsDatasourceGrant g : grants) {
            if ("ROLE".equalsIgnoreCase(g.getTargetType())) {
                roleIds.add(g.getTargetId());
            } else if ("DEPT".equalsIgnoreCase(g.getTargetType())) {
                deptIds.add(g.getTargetId());
            } else if ("USER".equalsIgnoreCase(g.getTargetType())) {
                userIds.add(g.getTargetId());
            }
        }
        Map<Long, String> roleNames = new HashMap<>();
        if (!roleIds.isEmpty()) {
            for (SysRole r : sysRoleMapper.selectBatchIds(roleIds)) {
                roleNames.put(r.getId(), r.getName());
            }
        }
        Map<Long, String> deptNames = new HashMap<>();
        if (!deptIds.isEmpty()) {
            for (SysDept d : sysDeptMapper.selectBatchIds(deptIds)) {
                deptNames.put(d.getId(), d.getName());
            }
        }
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(userIds)) {
                userNames.put(u.getId(), u.getRealName());
            }
        }

        List<DatasourceGrantVO> result = new ArrayList<>();
        for (DsDatasourceGrant g : grants) {
            DatasourceGrantVO vo = new DatasourceGrantVO();
            vo.setId(g.getId());
            vo.setDatasourceId(g.getDatasourceId());
            vo.setTargetType(g.getTargetType());
            vo.setTargetId(g.getTargetId());
            String tName = switch (g.getTargetType().toUpperCase()) {
                case "ROLE" -> roleNames.getOrDefault(g.getTargetId(), "");
                case "DEPT" -> deptNames.getOrDefault(g.getTargetId(), "");
                default -> userNames.getOrDefault(g.getTargetId(), "");
            };
            vo.setTargetName(tName);
            vo.setAllowRequest(Integer.valueOf(1).equals(g.getAllowRequest()));
            vo.setAllowWorkbench(Integer.valueOf(1).equals(g.getAllowWorkbench()));
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<DatasourceGrantVO> saveGrants(Long datasourceId, DatasourceGrantsSaveDTO dto) {
        if (getById(datasourceId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        dsDatasourceGrantMapper.delete(
                new LambdaQueryWrapper<DsDatasourceGrant>().eq(DsDatasourceGrant::getDatasourceId, datasourceId));
        if (dto != null && dto.getGrants() != null) {
            Set<String> seen = new HashSet<>();
            for (DatasourceGrantsSaveDTO.GrantItem item : dto.getGrants()) {
                if (item == null || !StringUtils.hasText(item.getTargetType()) || item.getTargetId() == null) {
                    continue;
                }
                String type = item.getTargetType().trim().toUpperCase();
                if (!VALID_GRANT_TYPES.contains(type)) {
                    throw new BusinessException("非法的授权对象类型：" + item.getTargetType());
                }
                String dedupKey = type + ":" + item.getTargetId();
                if (!seen.add(dedupKey)) {
                    continue;
                }
                DsDatasourceGrant grant = new DsDatasourceGrant();
                grant.setDatasourceId(datasourceId);
                grant.setTargetType(type);
                grant.setTargetId(item.getTargetId());
                grant.setAllowRequest(Boolean.TRUE.equals(item.getAllowRequest()) ? 1 : 0);
                grant.setAllowWorkbench(Boolean.TRUE.equals(item.getAllowWorkbench()) ? 1 : 0);
                dsDatasourceGrantMapper.insert(grant);
            }
        }
        sysAuditLogService.record("DATASOURCE", "SAVE_GRANTS", "DATASOURCE", String.valueOf(datasourceId),
                Map.of("grantCount", dto == null || dto.getGrants() == null ? 0 : dto.getGrants().size()),
                "SUCCESS", null);
        return listGrants(datasourceId);
    }

    @Override
    public void assertUserCanAccess(LoginUser loginUser, Long datasourceId, String scene) {
        DsDatasource ds = getById(datasourceId);
        if (ds == null || !Integer.valueOf(1).equals(ds.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在或已停用");
        }
        if (loginUser.isSuperAdmin() || loginUser.getUserId().equals(ds.getOwnerUserId())) {
            return;
        }
        Set<Long> allowedIds = resolveAuthorizedDatasourceIds(loginUser, scene);
        if (!allowedIds.contains(datasourceId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "您没有该数据源的访问授权");
        }
    }

    private Set<Long> resolveAuthorizedDatasourceIds(LoginUser loginUser, String scene) {
        boolean workbenchScene = "workbench".equalsIgnoreCase(scene);
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, loginUser.getUserId()));
        Set<Long> roleIds = new HashSet<>();
        for (SysUserRole ur : userRoles) {
            roleIds.add(ur.getRoleId());
        }
        Set<Long> deptIds = new HashSet<>();
        if (loginUser.getDeptId() != null) {
            deptIds.add(loginUser.getDeptId());
            SysDept userDept = sysDeptMapper.selectById(loginUser.getDeptId());
            if (userDept != null && StringUtils.hasText(userDept.getAncestors())) {
                for (String seg : userDept.getAncestors().split(",")) {
                    try {
                        long ancId = Long.parseLong(seg.trim());
                        if (ancId > 0) {
                            deptIds.add(ancId);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        List<DsDatasourceGrant> allGrants = dsDatasourceGrantMapper.selectList(
                new LambdaQueryWrapper<DsDatasourceGrant>()
                        .eq(workbenchScene, DsDatasourceGrant::getAllowWorkbench, 1)
                        .eq(!workbenchScene, DsDatasourceGrant::getAllowRequest, 1));
        Set<Long> allowedDsIds = new HashSet<>();
        for (DsDatasourceGrant g : allGrants) {
            if ("USER".equalsIgnoreCase(g.getTargetType()) && loginUser.getUserId().equals(g.getTargetId())) {
                allowedDsIds.add(g.getDatasourceId());
            } else if ("ROLE".equalsIgnoreCase(g.getTargetType()) && roleIds.contains(g.getTargetId())) {
                allowedDsIds.add(g.getDatasourceId());
            } else if ("DEPT".equalsIgnoreCase(g.getTargetType()) && deptIds.contains(g.getTargetId())) {
                allowedDsIds.add(g.getDatasourceId());
            }
        }
        return allowedDsIds;
    }

    private DsJdbcDriver requireDriver(Long driverId) {
        DsJdbcDriver driver = dsJdbcDriverMapper.selectById(driverId);
        if (driver == null || !Integer.valueOf(1).equals(driver.getStatus())) {
            throw new BusinessException("所选 JDBC 驱动不存在或已停用");
        }
        return driver;
    }

    private String resolveJdbcUrl(String explicitUrl, String template, String host, Integer port, String dbOrNs) {
        if (StringUtils.hasText(explicitUrl)) {
            return explicitUrl.trim();
        }
        String url = template == null ? "" : template;
        return url.replace("{host}", host)
                .replace("{port}", String.valueOf(port))
                .replace("{database}", dbOrNs)
                .replace("{namespace}", dbOrNs);
    }

    private List<DatasourceVO> assembleVOs(List<DsDatasource> list) {
        if (list == null || list.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> driverIds = new LinkedHashSet<>();
        Set<Long> ownerIds = new LinkedHashSet<>();
        for (DsDatasource ds : list) {
            if (ds.getDriverId() != null) {
                driverIds.add(ds.getDriverId());
            }
            if (ds.getOwnerUserId() != null) {
                ownerIds.add(ds.getOwnerUserId());
            }
        }
        Map<Long, DsJdbcDriver> driverMap = new HashMap<>();
        if (!driverIds.isEmpty()) {
            for (DsJdbcDriver d : dsJdbcDriverMapper.selectBatchIds(driverIds)) {
                driverMap.put(d.getId(), d);
            }
        }
        Map<Long, String> userMap = new HashMap<>();
        if (!ownerIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(ownerIds)) {
                userMap.put(u.getId(), u.getRealName());
            }
        }

        List<DatasourceVO> result = new ArrayList<>();
        for (DsDatasource ds : list) {
            DatasourceVO vo = new DatasourceVO();
            vo.setId(ds.getId());
            vo.setName(ds.getName());
            vo.setCode(ds.getCode());
            vo.setEnvTag(ds.getEnvTag());
            vo.setDriverId(ds.getDriverId());
            DsJdbcDriver drv = driverMap.get(ds.getDriverId());
            vo.setDriverName(drv == null ? "" : drv.getName());
            vo.setDbType(drv == null ? "" : drv.getDbType());
            vo.setHost(ds.getHost());
            vo.setPort(ds.getPort());
            vo.setDatabaseOrNs(ds.getDatabaseOrNs());
            vo.setJdbcUrl(ds.getJdbcUrl());
            vo.setUsername(ds.getUsername());
            vo.setHasPassword(StringUtils.hasText(ds.getPasswordCipher()));
            vo.setExtParamsJson(ds.getExtParamsJson());
            vo.setMaxPoolSize(ds.getMaxPoolSize());
            vo.setQueryTimeoutSec(ds.getQueryTimeoutSec());
            vo.setMaxPreviewRows(ds.getMaxPreviewRows());
            vo.setMaxExportRows(ds.getMaxExportRows());
            vo.setMetaSyncMode(ds.getMetaSyncMode());
            vo.setMetaFilterJson(ds.getMetaFilterJson());
            vo.setOwnerUserId(ds.getOwnerUserId());
            vo.setOwnerUserName(ds.getOwnerUserId() == null ? "" : userMap.getOrDefault(ds.getOwnerUserId(), ""));
            vo.setLastSyncTime(ds.getLastSyncTime());
            vo.setStatus(ds.getStatus());
            vo.setRemark(ds.getRemark());
            vo.setCreateTime(ds.getCreateTime());
            vo.setUpdateTime(ds.getUpdateTime());
            result.add(vo);
        }
        return result;
    }
}
