package com.easydata.datasource;

import com.easydata.crypto.AesGcmCryptoService;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 业务数据源独立 HikariCP 连接池管理器（保守连接配额 + Caché 2016.2 SELECT 1 活性检测）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class DatasourcePoolManager implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(DatasourcePoolManager.class);

    private final DsDatasourceMapper dsDatasourceMapper;
    private final DsJdbcDriverMapper dsJdbcDriverMapper;
    private final JdbcDriverManager jdbcDriverManager;
    private final AesGcmCryptoService cryptoService;
    private final ObjectMapper objectMapper;

    /** datasourceId -> PoolEntry */
    private final Map<Long, PoolEntry> pools = new ConcurrentHashMap<>();

    public DatasourcePoolManager(DsDatasourceMapper dsDatasourceMapper,
                                 DsJdbcDriverMapper dsJdbcDriverMapper,
                                 JdbcDriverManager jdbcDriverManager,
                                 AesGcmCryptoService cryptoService,
                                 ObjectMapper objectMapper) {
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.dsJdbcDriverMapper = dsJdbcDriverMapper;
        this.jdbcDriverManager = jdbcDriverManager;
        this.cryptoService = cryptoService;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取指定数据源的独立连接池连接
     *
     * @param datasourceId 数据源ID
     * @return JDBC Connection
     */
    public Connection getConnection(Long datasourceId) {
        PoolEntry entry = getOrCreatePool(datasourceId);
        try {
            return entry.dataSource.getConnection();
        } catch (Exception e) {
            throw new BusinessException("获取业务库连接失败：" + e.getMessage());
        }
    }

    /**
     * 获取或创建数据源对应的保守 HikariDataSource
     *
     * @param datasourceId 数据源ID
     * @return PoolEntry
     */
    public PoolEntry getOrCreatePool(Long datasourceId) {
        DsDatasource ds = dsDatasourceMapper.selectById(datasourceId);
        if (ds == null || !Integer.valueOf(1).equals(ds.getStatus())) {
            throw new BusinessException("数据源不存在或已停用");
        }
        DsJdbcDriver driver = dsJdbcDriverMapper.selectById(ds.getDriverId());
        if (driver == null || !Integer.valueOf(1).equals(driver.getStatus())) {
            throw new BusinessException("关联的 JDBC 驱动不存在或已停用");
        }

        String configSignature = buildConfigSignature(ds, driver);
        PoolEntry existing = pools.get(datasourceId);
        if (existing != null && configSignature.equals(existing.signature)) {
            return existing;
        }

        synchronized (this) {
            existing = pools.get(datasourceId);
            if (existing != null && configSignature.equals(existing.signature)) {
                return existing;
            }
            if (existing != null) {
                closeQuietly(existing.dataSource);
                pools.remove(datasourceId);
            }
            DriverShim shim = jdbcDriverManager.getOrLoadDriver(driver);
            String plainPwd = cryptoService.decrypt(ds.getPasswordCipher());
            Map<String, String> extParams = parseExtParams(ds.getExtParamsJson());
            IsolatedDriverDataSource isolatedDs = new IsolatedDriverDataSource(
                    shim, ds.getJdbcUrl(), ds.getUsername(), plainPwd, extParams);

            HikariConfig hc = new HikariConfig();
            hc.setPoolName("ED-DS-" + ds.getId() + "-" + ds.getCode());
            hc.setDataSource(isolatedDs);
            int maxPool = ds.getMaxPoolSize() == null ? 5 : Math.max(1, Math.min(ds.getMaxPoolSize(), 10));
            hc.setMaximumPoolSize(maxPool);
            hc.setMinimumIdle(1);
            hc.setConnectionTimeout(10_000L);
            hc.setIdleTimeout(180_000L);
            hc.setMaxLifetime(1_800_000L);
            // InterSystems Caché 2016.2 等老版驱动严禁依赖 Connection.isValid()，强制配置 connectionTestQuery
            hc.setConnectionTestQuery(resolveTestQuery(driver.getDbType()));

            HikariDataSource hikariDataSource = new HikariDataSource(hc);
            PoolEntry created = new PoolEntry(ds.getDriverId(), driver.getDbType(), configSignature, hikariDataSource);
            pools.put(datasourceId, created);
            log.info("创建数据源隔离连接池：dsId={}, code={}, dbType={}, maxPool={}, testQuery={}",
                    ds.getId(), ds.getCode(), driver.getDbType(), maxPool, hc.getConnectionTestQuery());
            return created;
        }
    }

    /**
     * 实时测试连通性（不建立持久化连接池；执行方言活性探测 SQL 并返回耗时与版本信息）
     *
     * @param driver        驱动配置
     * @param jdbcUrl       JDBC URL
     * @param username      数据库账号
     * @param plainPassword 数据库明文密码
     * @param extParamsJson 附加连接参数 JSON
     * @return 测试结果
     */
    public TestConnectionResult testDirectConnection(DsJdbcDriver driver,
                                                     String jdbcUrl,
                                                     String username,
                                                     String plainPassword,
                                                     String extParamsJson) {
        long start = System.currentTimeMillis();
        String testQuery = resolveTestQuery(driver.getDbType());
        try {
            DriverShim shim = jdbcDriverManager.getOrLoadDriver(driver);
            Map<String, String> extParams = parseExtParams(extParamsJson);
            IsolatedDriverDataSource isolatedDs = new IsolatedDriverDataSource(
                    shim, jdbcUrl, username, plainPassword, extParams);
            try (Connection conn = isolatedDs.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.setQueryTimeout(10);
                try (ResultSet rs = stmt.executeQuery(testQuery)) {
                    if (rs.next()) {
                        rs.getObject(1);
                    }
                }
                String dbVersion = "";
                try {
                    DatabaseMetaData meta = conn.getMetaData();
                    dbVersion = meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion();
                } catch (Exception ignored) {
                }
                long latency = System.currentTimeMillis() - start;
                return new TestConnectionResult(true, latency, dbVersion.trim(),
                        "连接成功（" + testQuery + " 验证通过）");
            }
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            return new TestConnectionResult(false, latency, "", "连接失败：" + e.getMessage());
        }
    }

    /**
     * 关闭并驱逐指定数据源连接池
     *
     * @param datasourceId 数据源ID
     */
    public void evictPool(Long datasourceId) {
        if (datasourceId == null) {
            return;
        }
        PoolEntry removed = pools.remove(datasourceId);
        if (removed != null) {
            closeQuietly(removed.dataSource);
            log.info("已优雅关闭数据源连接池：dsId={}", datasourceId);
        }
    }

    /**
     * 驱逐引用指定驱动的全部连接池（更新驱动 JAR 时调用）
     *
     * @param driverId 驱动ID
     */
    public void evictByDriverId(Long driverId) {
        if (driverId == null) {
            return;
        }
        for (Map.Entry<Long, PoolEntry> entry : pools.entrySet()) {
            if (driverId.equals(entry.getValue().driverId)) {
                evictPool(entry.getKey());
            }
        }
    }

    /**
     * 按方言返回连接活性测试语句（Caché 2016.2 固定使用 SELECT 1）
     *
     * @param dbType 方言类型
     * @return 测试 SQL
     */
    public String resolveTestQuery(String dbType) {
        if (dbType != null && "ORACLE".equalsIgnoreCase(dbType.trim())) {
            return "SELECT 1 FROM DUAL";
        }
        return "SELECT 1";
    }

    @Override
    public void destroy() {
        for (PoolEntry entry : pools.values()) {
            closeQuietly(entry.dataSource);
        }
        pools.clear();
    }

    private String buildConfigSignature(DsDatasource ds, DsJdbcDriver driver) {
        return ds.getDriverId() + "|" + driver.getSha256() + "|" + ds.getJdbcUrl()
                + "|" + ds.getUsername() + "|" + ds.getPasswordCipher()
                + "|" + ds.getMaxPoolSize() + "|" + ds.getExtParamsJson();
    }

    private Map<String, String> parseExtParams(String extParamsJson) {
        if (!StringUtils.hasText(extParamsJson)) {
            return Collections.emptyMap();
        }
        try {
            Map<String, String> parsed = objectMapper.readValue(extParamsJson, new TypeReference<Map<String, String>>() {
            });
            return parsed == null ? Collections.emptyMap() : parsed;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private void closeQuietly(HikariDataSource ds) {
        if (ds != null && !ds.isClosed()) {
            try {
                ds.close();
            } catch (Exception e) {
                log.warn("关闭 HikariDataSource 异常：{}", e.getMessage());
            }
        }
    }

    /**
     * 已缓存连接池条目
     */
    public static class PoolEntry {
        private final Long driverId;
        private final String dbType;
        private final String signature;
        private final HikariDataSource dataSource;

        public PoolEntry(Long driverId, String dbType, String signature, HikariDataSource dataSource) {
            this.driverId = driverId;
            this.dbType = dbType;
            this.signature = signature;
            this.dataSource = dataSource;
        }

        public Long getDriverId() {
            return driverId;
        }

        public String getDbType() {
            return dbType;
        }

        public HikariDataSource getDataSource() {
            return dataSource;
        }
    }

    /**
     * 连通性测试结果
     */
    public static class TestConnectionResult {
        private final boolean ok;
        private final long latencyMs;
        private final String dbVersion;
        private final String message;

        public TestConnectionResult(boolean ok, long latencyMs, String dbVersion, String message) {
            this.ok = ok;
            this.latencyMs = latencyMs;
            this.dbVersion = dbVersion;
            this.message = message;
        }

        public boolean isOk() {
            return ok;
        }

        public long getLatencyMs() {
            return latencyMs;
        }

        public String getDbVersion() {
            return dbVersion;
        }

        public String getMessage() {
            return message;
        }
    }
}
