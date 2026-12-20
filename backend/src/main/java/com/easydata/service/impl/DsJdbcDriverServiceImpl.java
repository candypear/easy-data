package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.datasource.DatasourcePoolManager;
import com.easydata.datasource.JdbcDriverManager;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.entity.SysUser;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DsJdbcDriverService;
import com.easydata.service.SysAuditLogService;
import com.easydata.storage.StorageService;
import com.easydata.vo.JdbcDriverTemplateVO;
import com.easydata.vo.JdbcDriverVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 自定义 JDBC 驱动仓库服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DsJdbcDriverServiceImpl extends ServiceImpl<DsJdbcDriverMapper, DsJdbcDriver> implements DsJdbcDriverService {

    private static final long MAX_JAR_BYTES = 50L * 1024 * 1024;
    private static final Set<String> VALID_DB_TYPES = Set.of("CACHE", "MYSQL", "POSTGRESQL", "ORACLE", "SQLSERVER");

    private final DsDatasourceMapper dsDatasourceMapper;
    private final SysUserMapper sysUserMapper;
    private final StorageService storageService;
    private final JdbcDriverManager jdbcDriverManager;
    private final DatasourcePoolManager datasourcePoolManager;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;

    public DsJdbcDriverServiceImpl(DsDatasourceMapper dsDatasourceMapper,
                                   SysUserMapper sysUserMapper,
                                   StorageService storageService,
                                   JdbcDriverManager jdbcDriverManager,
                                   DatasourcePoolManager datasourcePoolManager,
                                   SysAuditLogService sysAuditLogService,
                                   ObjectMapper objectMapper) {
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.sysUserMapper = sysUserMapper;
        this.storageService = storageService;
        this.jdbcDriverManager = jdbcDriverManager;
        this.datasourcePoolManager = datasourcePoolManager;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<JdbcDriverTemplateVO> listTemplates() {
        List<JdbcDriverTemplateVO> list = new ArrayList<>();
        list.add(new JdbcDriverTemplateVO(
                "CACHE",
                "InterSystems Caché",
                "com.intersys.jdbc.CacheDriver",
                "jdbc:Cache://{host}:{port}/{database}",
                1972,
                "SELECT 1",
                "现场版本 cache-2016.2.3.903.10.20040；库名处填写 Namespace（如 DHC-APP / USER），请上传 cachejdbc.jar 或 cachedb.jar"));
        list.add(new JdbcDriverTemplateVO(
                "MYSQL",
                "MySQL",
                "com.mysql.cj.jdbc.Driver",
                "jdbc:mysql://{host}:{port}/{database}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true",
                3306,
                "SELECT 1",
                "支持 MySQL 5.7 / 8.0 / 8.4；推荐使用只读账号"));
        list.add(new JdbcDriverTemplateVO(
                "POSTGRESQL",
                "PostgreSQL",
                "org.postgresql.Driver",
                "jdbc:postgresql://{host}:{port}/{database}",
                5432,
                "SELECT 1",
                "支持 PostgreSQL 12+"));
        list.add(new JdbcDriverTemplateVO(
                "ORACLE",
                "Oracle",
                "oracle.jdbc.OracleDriver",
                "jdbc:oracle:thin:@//{host}:{port}/{database}",
                1521,
                "SELECT 1 FROM DUAL",
                "库名处填写 Service Name；上传 ojdbc8.jar / ojdbc11.jar"));
        list.add(new JdbcDriverTemplateVO(
                "SQLSERVER",
                "SQL Server",
                "com.microsoft.sqlserver.jdbc.SQLServerDriver",
                "jdbc:sqlserver://{host}:{port};databaseName={database};encrypt=false",
                1433,
                "SELECT 1",
                "支持 SQL Server 2016+"));
        return list;
    }

    @Override
    public IPage<JdbcDriverVO> pageDrivers(Page<JdbcDriverVO> page, String dbType, String keyword, Integer status) {
        LambdaQueryWrapper<DsJdbcDriver> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dbType)) {
            wrapper.eq(DsJdbcDriver::getDbType, dbType.trim().toUpperCase());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DsJdbcDriver::getName, kw)
                    .or().like(DsJdbcDriver::getDriverVersion, kw)
                    .or().like(DsJdbcDriver::getDriverClass, kw));
        }
        if (status != null) {
            wrapper.eq(DsJdbcDriver::getStatus, status);
        }
        wrapper.orderByDesc(DsJdbcDriver::getCreateTime).orderByDesc(DsJdbcDriver::getId);

        Page<DsJdbcDriver> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<DsJdbcDriver> result = page(entityPage, wrapper);

        Page<JdbcDriverVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleVOs(result.getRecords()));
        return voPage;
    }

    @Override
    public JdbcDriverVO getDriverDetail(Long id) {
        DsJdbcDriver entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "驱动不存在");
        }
        return assembleVOs(Collections.singletonList(entity)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public JdbcDriverVO registerDriver(MultipartFile[] files,
                                       String name,
                                       String dbType,
                                       String driverVersion,
                                       String driverClass,
                                       String urlTemplate,
                                       Integer defaultPort,
                                       Integer status,
                                       String remark) {
        if (files == null || files.length == 0) {
            throw new BusinessException("请至少上传 1 个驱动 JAR 文件");
        }
        if (!StringUtils.hasText(name)) {
            throw new BusinessException("驱动名称不能为空");
        }
        String normalizedDbType = normalizeDbType(dbType);
        JdbcDriverTemplateVO template = findTemplate(normalizedDbType);
        String finalDriverClass = StringUtils.hasText(driverClass) ? driverClass.trim() : template.getDriverClass();
        String finalUrlTemplate = StringUtils.hasText(urlTemplate) ? urlTemplate.trim() : template.getUrlTemplate();
        int finalPort = defaultPort == null ? template.getDefaultPort() : defaultPort;

        StoredJars storedJars = storeAndValidateJars(files, finalDriverClass);

        DsJdbcDriver entity = new DsJdbcDriver();
        entity.setName(name.trim());
        entity.setDbType(normalizedDbType);
        entity.setDriverVersion(StringUtils.hasText(driverVersion) ? driverVersion.trim() : "custom");
        entity.setDriverClass(finalDriverClass);
        entity.setUrlTemplate(finalUrlTemplate);
        entity.setDefaultPort(finalPort);
        entity.setJarPathsJson(toJson(storedJars.jarPaths));
        entity.setSha256(storedJars.primarySha256);
        entity.setUploaderId(SecurityUtils.getCurrentUserId());
        entity.setStatus(status == null ? 1 : status);
        entity.setRemark(remark);
        save(entity);

        sysAuditLogService.record("DRIVER", "UPLOAD", "JDBC_DRIVER", String.valueOf(entity.getId()),
                Map.of("name", entity.getName(), "dbType", normalizedDbType, "version", entity.getDriverVersion(), "sha256", entity.getSha256()),
                "SUCCESS", null);
        return getDriverDetail(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public JdbcDriverVO updateDriver(Long id,
                                     MultipartFile[] files,
                                     String name,
                                     String dbType,
                                     String driverVersion,
                                     String driverClass,
                                     String urlTemplate,
                                     Integer defaultPort,
                                     Integer status,
                                     String remark) {
        DsJdbcDriver existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "驱动不存在");
        }
        if (StringUtils.hasText(name)) {
            existing.setName(name.trim());
        }
        if (StringUtils.hasText(dbType)) {
            existing.setDbType(normalizeDbType(dbType));
        }
        if (StringUtils.hasText(driverVersion)) {
            existing.setDriverVersion(driverVersion.trim());
        }
        String nextDriverClass = StringUtils.hasText(driverClass) ? driverClass.trim() : existing.getDriverClass();
        existing.setDriverClass(nextDriverClass);
        if (StringUtils.hasText(urlTemplate)) {
            existing.setUrlTemplate(urlTemplate.trim());
        }
        if (defaultPort != null) {
            existing.setDefaultPort(defaultPort);
        }
        if (status != null) {
            existing.setStatus(status);
        }
        if (remark != null) {
            existing.setRemark(remark);
        }

        boolean jarsReplaced = files != null && files.length > 0;
        if (jarsReplaced) {
            StoredJars storedJars = storeAndValidateJars(files, nextDriverClass);
            existing.setJarPathsJson(toJson(storedJars.jarPaths));
            existing.setSha256(storedJars.primarySha256);
        } else if (StringUtils.hasText(driverClass)) {
            jdbcDriverManager.validateDriverClass(jdbcDriverManager.parseJarPaths(existing.getJarPathsJson()), nextDriverClass);
        }

        updateById(existing);
        // 优雅回收旧连接池与隔离类加载器
        datasourcePoolManager.evictByDriverId(id);
        jdbcDriverManager.evictDriver(id);

        sysAuditLogService.record("DRIVER", "UPDATE", "JDBC_DRIVER", String.valueOf(id),
                Map.of("name", existing.getName(), "jarsReplaced", jarsReplaced, "sha256", existing.getSha256()),
                "SUCCESS", null);
        return getDriverDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDriver(Long id) {
        DsJdbcDriver existing = getById(id);
        if (existing == null) {
            return;
        }
        long refCount = dsDatasourceMapper.selectCount(
                new LambdaQueryWrapper<DsDatasource>().eq(DsDatasource::getDriverId, id));
        if (refCount > 0) {
            throw new BusinessException("仍有 " + refCount + " 个数据源引用此驱动，请先解绑或删除对应数据源");
        }
        datasourcePoolManager.evictByDriverId(id);
        jdbcDriverManager.evictDriver(id);
        removeById(id);
        sysAuditLogService.record("DRIVER", "DELETE", "JDBC_DRIVER", String.valueOf(id),
                Map.of("name", existing.getName()), "SUCCESS", null);
    }

    private StoredJars storeAndValidateJars(MultipartFile[] files, String driverClass) {
        List<String> storedPaths = new ArrayList<>();
        String primarySha256 = null;
        try {
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) {
                    continue;
                }
                String origName = file.getOriginalFilename();
                if (!StringUtils.hasText(origName) || !origName.toLowerCase().endsWith(".jar")) {
                    throw new BusinessException("仅允许上传 .jar 格式的 JDBC 驱动文件：" + origName);
                }
                if (file.getSize() > MAX_JAR_BYTES) {
                    throw new BusinessException("单个驱动 JAR 不能超过 50MB：" + origName);
                }
                verifyZipMagic(file);
                StorageService.StoredFileInfo info = storageService.store("drivers", origName, file.getInputStream());
                storedPaths.add(info.getRelativePath());
                if (primarySha256 == null) {
                    primarySha256 = info.getSha256();
                }
            }
            if (storedPaths.isEmpty()) {
                throw new BusinessException("上传的 JAR 文件为空");
            }
            // 立即在隔离类加载器中验证 Driver 类存在且实现 java.sql.Driver
            jdbcDriverManager.validateDriverClass(storedPaths, driverClass);
            return new StoredJars(storedPaths, primarySha256);
        } catch (BusinessException e) {
            for (String path : storedPaths) {
                storageService.delete(path);
            }
            throw e;
        } catch (IOException e) {
            for (String path : storedPaths) {
                storageService.delete(path);
            }
            throw new BusinessException("保存驱动 JAR 文件失败：" + e.getMessage());
        }
    }

    private void verifyZipMagic(MultipartFile file) throws IOException {
        try (InputStream is = file.getInputStream()) {
            byte[] magic = new byte[4];
            int n = is.read(magic);
            if (n < 4 || magic[0] != 0x50 || magic[1] != 0x4B || magic[2] != 0x03 || magic[3] != 0x04) {
                throw new BusinessException("文件不是合法的 JAR/ZIP 归档格式：" + file.getOriginalFilename());
            }
        }
    }

    private String normalizeDbType(String dbType) {
        if (!StringUtils.hasText(dbType)) {
            throw new BusinessException("数据库方言类型不能为空");
        }
        String normalized = dbType.trim().toUpperCase();
        if (!VALID_DB_TYPES.contains(normalized)) {
            throw new BusinessException("不支持的数据库方言类型：" + dbType);
        }
        return normalized;
    }

    private JdbcDriverTemplateVO findTemplate(String dbType) {
        for (JdbcDriverTemplateVO t : listTemplates()) {
            if (t.getDbType().equalsIgnoreCase(dbType)) {
                return t;
            }
        }
        return listTemplates().get(0);
    }

    private List<JdbcDriverVO> assembleVOs(List<DsJdbcDriver> drivers) {
        if (drivers == null || drivers.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uploaderIds = new LinkedHashSet<>();
        List<Long> driverIds = new ArrayList<>();
        for (DsJdbcDriver d : drivers) {
            driverIds.add(d.getId());
            if (d.getUploaderId() != null) {
                uploaderIds.add(d.getUploaderId());
            }
        }
        Map<Long, String> userMap = new HashMap<>();
        if (!uploaderIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(uploaderIds)) {
                userMap.put(u.getId(), u.getRealName());
            }
        }
        Map<Long, Long> refCountMap = new HashMap<>();
        List<DsDatasource> dsList = dsDatasourceMapper.selectList(
                new LambdaQueryWrapper<DsDatasource>().in(DsDatasource::getDriverId, driverIds));
        for (DsDatasource ds : dsList) {
            refCountMap.merge(ds.getDriverId(), 1L, Long::sum);
        }

        List<JdbcDriverVO> result = new ArrayList<>();
        for (DsJdbcDriver d : drivers) {
            JdbcDriverVO vo = new JdbcDriverVO();
            vo.setId(d.getId());
            vo.setName(d.getName());
            vo.setDbType(d.getDbType());
            vo.setDriverVersion(d.getDriverVersion());
            vo.setDriverClass(d.getDriverClass());
            vo.setUrlTemplate(d.getUrlTemplate());
            vo.setDefaultPort(d.getDefaultPort());
            vo.setJarPaths(jdbcDriverManager.parseJarPaths(d.getJarPathsJson()));
            vo.setSha256(d.getSha256());
            vo.setUploaderId(d.getUploaderId());
            vo.setUploaderName(userMap.getOrDefault(d.getUploaderId(), ""));
            vo.setStatus(d.getStatus());
            vo.setReferencedDatasourceCount(refCountMap.getOrDefault(d.getId(), 0L));
            vo.setRemark(d.getRemark());
            vo.setCreateTime(d.getCreateTime());
            vo.setUpdateTime(d.getUpdateTime());
            result.add(vo);
        }
        return result;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new BusinessException("序列化驱动路径失败");
        }
    }

    private static class StoredJars {
        private final List<String> jarPaths;
        private final String primarySha256;

        private StoredJars(List<String> jarPaths, String primarySha256) {
            this.jarPaths = jarPaths;
            this.primarySha256 = primarySha256;
        }
    }
}
