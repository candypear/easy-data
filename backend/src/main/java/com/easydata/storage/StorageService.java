package com.easydata.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * 受控文件存储服务抽象接口（默认本地受控目录，预留 MinIO/OSS 扩展）
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface StorageService {

    /**
     * 将输入流安全写入指定业务子目录，返回存储元信息（相对路径、大小、SHA-256）
     *
     * @param category         存储分区：uploads / drivers / exports
     * @param originalFilename 原始文件名
     * @param inputStream      文件流
     * @return 存储结果
     * @throws IOException 写入失败
     */
    StoredFileInfo store(String category, String originalFilename, InputStream inputStream) throws IOException;

    /**
     * 根据相对路径解析真实物理路径（内置路径穿越防护）
     *
     * @param relativePath 相对路径
     * @return 规范化后的物理路径
     */
    Path resolvePath(String relativePath);

    /**
     * 安全删除受控目录下的物理文件
     *
     * @param relativePath 相对路径
     * @return 是否成功删除
     */
    boolean delete(String relativePath);

    /**
     * 获取指定分区的绝对目录
     *
     * @param category 分区名
     * @return 目录路径
     */
    Path getCategoryDir(String category);

    /**
     * 文件落盘结果元信息
     */
    class StoredFileInfo {

        private final String relativePath;
        private final long size;
        private final String sha256;

        public StoredFileInfo(String relativePath, long size, String sha256) {
            this.relativePath = relativePath;
            this.size = size;
            this.sha256 = sha256;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public long getSize() {
            return size;
        }

        public String getSha256() {
            return sha256;
        }
    }
}
