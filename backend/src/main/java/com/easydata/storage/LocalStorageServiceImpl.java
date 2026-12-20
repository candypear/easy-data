package com.easydata.storage;

import com.easydata.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 基于本地受控目录的文件存储实现（严禁映射到 Web 静态资源路径）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class LocalStorageServiceImpl implements StorageService {

    private static final DateTimeFormatter DATE_DIR_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final Path rootDir;

    public LocalStorageServiceImpl(@Value("${easydata.storage.root-dir:./data}") String rootDirPath) {
        this.rootDir = Paths.get(rootDirPath).toAbsolutePath().normalize();
    }

    @Override
    public StoredFileInfo store(String category, String originalFilename, InputStream inputStream) throws IOException {
        String safeCategory = sanitizeSegment(category);
        String ext = extractSafeExtension(originalFilename);
        String dateDir = LocalDate.now().format(DATE_DIR_FMT);
        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;
        String relativePath = safeCategory + "/" + dateDir + "/" + storedName;

        Path targetPath = resolvePath(relativePath);
        Files.createDirectories(targetPath.getParent());

        MessageDigest sha256 = newSha256();
        long totalBytes = 0L;
        try (DigestInputStream dis = new DigestInputStream(inputStream, sha256);
             OutputStream os = Files.newOutputStream(targetPath)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = dis.read(buf)) != -1) {
                os.write(buf, 0, n);
                totalBytes += n;
            }
        }
        return new StoredFileInfo(relativePath, totalBytes, toHex(sha256.digest()));
    }

    @Override
    public Path resolvePath(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            throw new BusinessException("文件路径不能为空");
        }
        Path resolved = rootDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BusinessException("非法的文件访问路径");
        }
        return resolved;
    }

    @Override
    public boolean delete(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return false;
        }
        try {
            Path path = resolvePath(relativePath);
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public Path getCategoryDir(String category) {
        Path dir = resolvePath(sanitizeSegment(category));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new BusinessException("创建存储目录失败");
        }
        return dir;
    }

    private String sanitizeSegment(String segment) {
        if (!StringUtils.hasText(segment)) {
            return "uploads";
        }
        String clean = segment.replaceAll("[^a-zA-Z0-9_-]", "");
        return clean.isEmpty() ? "uploads" : clean;
    }

    private String extractSafeExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == filename.length() - 1) {
            return "";
        }
        String ext = filename.substring(dotIdx).toLowerCase();
        if (!ext.matches("^\\.[a-z0-9]{1,10}$")) {
            return "";
        }
        return ext;
    }

    private MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private String toHex(byte[] digest) {
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
