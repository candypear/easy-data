package com.easydata.datasource;

import com.easydata.entity.DsJdbcDriver;
import com.easydata.exception.BusinessException;
import com.easydata.storage.StorageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 隔离 JDBC 驱动类加载器管理器（按 driverId + sha256 缓存，负责校验与生命周期回收）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class JdbcDriverManager implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(JdbcDriverManager.class);

    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    /** driverId -> LoadedDriverHolder */
    private final Map<Long, LoadedDriverHolder> cache = new ConcurrentHashMap<>();

    public JdbcDriverManager(StorageService storageService, ObjectMapper objectMapper) {
        this.storageService = storageService;
        this.objectMapper = objectMapper;
    }

    /**
     * 校验上传的 JAR 文件集合中可加载目标 java.sql.Driver 类（不持久化缓存，校验完立即关闭类加载器）
     *
     * @param jarRelativePaths JAR 相对路径列表
     * @param driverClassName  Driver 全限定类名
     */
    public void validateDriverClass(List<String> jarRelativePaths, String driverClassName) {
        URL[] urls = resolveJarUrls(jarRelativePaths);
        try (ChildFirstUrlClassLoader cl = new ChildFirstUrlClassLoader(urls, JdbcDriverManager.class.getClassLoader())) {
            Class<?> cls = cl.loadClass(driverClassName.trim());
            if (!Driver.class.isAssignableFrom(cls)) {
                throw new BusinessException("指定类名未实现 java.sql.Driver 接口：" + driverClassName);
            }
            cls.getDeclaredConstructor().newInstance();
        } catch (BusinessException e) {
            throw e;
        } catch (ClassNotFoundException e) {
            throw new BusinessException("在上传的 JAR 中未找到驱动类：" + driverClassName);
        } catch (Exception e) {
            throw new BusinessException("驱动类加载校验失败：" + e.getMessage());
        }
    }

    /**
     * 获取或创建指定驱动记录的隔离 DriverShim
     *
     * @param driverEntity 驱动配置实体
     * @return 隔离加载后的 DriverShim
     */
    public DriverShim getOrLoadDriver(DsJdbcDriver driverEntity) {
        String fingerprint = driverEntity.getSha256() + "|" + driverEntity.getDriverClass();
        LoadedDriverHolder existing = cache.get(driverEntity.getId());
        if (existing != null && fingerprint.equals(existing.fingerprint)) {
            return existing.driverShim;
        }
        synchronized (this) {
            existing = cache.get(driverEntity.getId());
            if (existing != null && fingerprint.equals(existing.fingerprint)) {
                return existing.driverShim;
            }
            if (existing != null) {
                closeQuietly(existing.classLoader);
                cache.remove(driverEntity.getId());
            }
            List<String> jarPaths = parseJarPaths(driverEntity.getJarPathsJson());
            URL[] urls = resolveJarUrls(jarPaths);
            ChildFirstUrlClassLoader cl = new ChildFirstUrlClassLoader(urls, JdbcDriverManager.class.getClassLoader());
            try {
                Class<?> cls = cl.loadClass(driverEntity.getDriverClass().trim());
                if (!Driver.class.isAssignableFrom(cls)) {
                    closeQuietly(cl);
                    throw new BusinessException("目标类未实现 java.sql.Driver：" + driverEntity.getDriverClass());
                }
                Driver rawDriver = (Driver) cls.getDeclaredConstructor().newInstance();
                DriverShim shim = new DriverShim(rawDriver);
                cache.put(driverEntity.getId(), new LoadedDriverHolder(fingerprint, cl, shim));
                log.info("隔离加载 JDBC 驱动成功：driverId={}, dbType={}, class={}",
                        driverEntity.getId(), driverEntity.getDbType(), driverEntity.getDriverClass());
                return shim;
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                closeQuietly(cl);
                throw new BusinessException("加载隔离 JDBC 驱动失败：" + e.getMessage());
            }
        }
    }

    /**
     * 驱逐并关闭指定驱动的隔离类加载器（编辑/删除驱动时调用，防 Metaspace 泄漏）
     *
     * @param driverId 驱动ID
     */
    public void evictDriver(Long driverId) {
        if (driverId == null) {
            return;
        }
        LoadedDriverHolder removed = cache.remove(driverId);
        if (removed != null) {
            closeQuietly(removed.classLoader);
            log.info("已回收 JDBC 驱动隔离类加载器：driverId={}", driverId);
        }
    }

    /**
     * 解析存储的 JAR 相对路径 JSON 数组
     *
     * @param jarPathsJson JSON 数组字符串
     * @return 路径列表
     */
    public List<String> parseJarPaths(String jarPathsJson) {
        try {
            List<String> paths = objectMapper.readValue(jarPathsJson, new TypeReference<List<String>>() {
            });
            if (paths == null || paths.isEmpty()) {
                throw new BusinessException("驱动未绑定任何 JAR 文件");
            }
            return paths;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("驱动 JAR 路径配置损坏");
        }
    }

    @Override
    public void destroy() {
        for (LoadedDriverHolder holder : cache.values()) {
            closeQuietly(holder.classLoader);
        }
        cache.clear();
    }

    private URL[] resolveJarUrls(List<String> relativePaths) {
        List<URL> urls = new ArrayList<>();
        for (String rel : relativePaths) {
            Path path = storageService.resolvePath(rel);
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                throw new BusinessException("驱动 JAR 文件缺失：" + rel);
            }
            try {
                urls.add(path.toUri().toURL());
            } catch (IOException e) {
                throw new BusinessException("构建 JAR URL 失败：" + rel);
            }
        }
        return urls.toArray(new URL[0]);
    }

    private void closeQuietly(ChildFirstUrlClassLoader cl) {
        if (cl != null) {
            try {
                cl.close();
            } catch (IOException e) {
                log.warn("关闭隔离类加载器失败：{}", e.getMessage());
            }
        }
    }

    private static class LoadedDriverHolder {
        private final String fingerprint;
        private final ChildFirstUrlClassLoader classLoader;
        private final DriverShim driverShim;

        private LoadedDriverHolder(String fingerprint, ChildFirstUrlClassLoader classLoader, DriverShim driverShim) {
            this.fingerprint = fingerprint;
            this.classLoader = classLoader;
            this.driverShim = driverShim;
        }
    }
}
