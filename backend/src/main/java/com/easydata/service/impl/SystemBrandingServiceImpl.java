package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.common.ResultCode;
import com.easydata.dto.SystemBrandingUpdateDTO;
import com.easydata.entity.SysConfig;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysConfigMapper;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SystemBrandingService;
import com.easydata.storage.StorageService;
import com.easydata.vo.SystemBrandingVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 系统品牌配置服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SystemBrandingServiceImpl implements SystemBrandingService {

    private static final Logger log = LoggerFactory.getLogger(SystemBrandingServiceImpl.class);

    static final String KEY_APP_NAME = "branding.app_name";
    static final String KEY_LOGO_TEXT = "branding.logo_text";
    static final String KEY_LOGO_PATH = "branding.logo_path";
    static final String KEY_LOGO_MIME = "branding.logo_mime";
    static final String KEY_LOGO_VERSION = "branding.logo_version";
    static final String KEY_COPYRIGHT = "branding.copyright";

    private static final String DEFAULT_APP_NAME = "Easy Data";
    private static final String DEFAULT_LOGO_TEXT = "Easy Data";
    private static final String DEFAULT_COPYRIGHT = "© 2026 Easy Data";
    private static final long MAX_LOGO_BYTES = 2L * 1024 * 1024;

    private static final List<String> BRANDING_KEYS = Arrays.asList(
            KEY_APP_NAME, KEY_LOGO_TEXT, KEY_LOGO_PATH, KEY_LOGO_MIME, KEY_LOGO_VERSION, KEY_COPYRIGHT
    );

    private static final Map<String, String> EXT_MIME_MAP = Map.of(
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp",
            "gif", "image/gif",
            "ico", "image/x-icon",
            "svg", "image/svg+xml"
    );

    private static final Pattern SVG_SCRIPT_PATTERN = Pattern.compile(
            "<\\s*(script|foreignobject|iframe|object|embed)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern SVG_EVENT_PATTERN = Pattern.compile(
            "\\bon[a-z]+\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern SVG_JS_URI_PATTERN = Pattern.compile(
            "(javascript|vbscript)\\s*:", Pattern.CASE_INSENSITIVE);

    private final SysConfigMapper sysConfigMapper;
    private final StorageService storageService;
    private final SysAuditLogService sysAuditLogService;

    public SystemBrandingServiceImpl(SysConfigMapper sysConfigMapper,
                                     StorageService storageService,
                                     SysAuditLogService sysAuditLogService) {
        this.sysConfigMapper = sysConfigMapper;
        this.storageService = storageService;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public SystemBrandingVO getBranding() {
        return buildVO(loadConfigMap());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemBrandingVO updateBranding(SystemBrandingUpdateDTO dto) {
        String appName = dto.getAppName().trim();
        String logoText = StringUtils.hasText(dto.getLogoText()) ? dto.getLogoText().trim() : appName;
        String copyright = dto.getCopyright() == null ? "" : dto.getCopyright().trim();

        upsertConfig(KEY_APP_NAME, appName, "系统全称（浏览器标题、登录页、监控大屏）");
        upsertConfig(KEY_LOGO_TEXT, logoText, "Logo 旁短标题（侧边栏、顶栏）");
        upsertConfig(KEY_COPYRIGHT, copyright, "登录页底部版权信息");

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("appName", appName);
        detail.put("logoText", logoText);
        detail.put("copyright", copyright);
        sysAuditLogService.record("system", "UPDATE_BRANDING", "sys_config", "branding", detail, "SUCCESS", null);

        return getBranding();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemBrandingVO uploadLogo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择要上传的 Logo 图片");
        }
        if (file.getSize() > MAX_LOGO_BYTES) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "Logo 图片大小不能超过 2MB");
        }
        String originalFilename = file.getOriginalFilename();
        String ext = extractExtension(originalFilename);
        String mimeType = EXT_MIME_MAP.get(ext);
        if (mimeType == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "仅支持 png、jpg、jpeg、webp、gif、ico、svg 格式的图片");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "读取上传文件失败");
        }
        if (content.length == 0 || content.length > MAX_LOGO_BYTES) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "Logo 图片大小非法或超过 2MB");
        }
        validateImageContent(ext, content);

        Map<String, String> existing = loadConfigMap();
        String oldPath = existing.getOrDefault(KEY_LOGO_PATH, "");

        StorageService.StoredFileInfo stored;
        try {
            stored = storageService.store("uploads", "logo." + ext, new ByteArrayInputStream(content));
        } catch (IOException e) {
            log.error("保存系统 Logo 文件失败", e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "保存 Logo 文件失败");
        }

        String version = String.valueOf(System.currentTimeMillis());
        upsertConfig(KEY_LOGO_PATH, stored.getRelativePath(), "自定义 Logo 存储相对路径（留空使用默认图标）");
        upsertConfig(KEY_LOGO_MIME, mimeType, "自定义 Logo MIME 类型");
        upsertConfig(KEY_LOGO_VERSION, version, "自定义 Logo 更新版本号（防浏览器缓存）");

        if (StringUtils.hasText(oldPath) && !oldPath.equals(stored.getRelativePath())) {
            storageService.delete(oldPath);
        }

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("filename", originalFilename);
        detail.put("ext", ext);
        detail.put("size", stored.getSize());
        detail.put("sha256", stored.getSha256());
        sysAuditLogService.record("system", "UPLOAD_LOGO", "sys_config", "branding.logo", detail, "SUCCESS", null);

        return getBranding();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemBrandingVO resetLogo() {
        Map<String, String> existing = loadConfigMap();
        String oldPath = existing.getOrDefault(KEY_LOGO_PATH, "");

        upsertConfig(KEY_LOGO_PATH, "", "自定义 Logo 存储相对路径（留空使用默认图标）");
        upsertConfig(KEY_LOGO_MIME, "", "自定义 Logo MIME 类型");
        upsertConfig(KEY_LOGO_VERSION, "", "自定义 Logo 更新版本号（防浏览器缓存）");

        if (StringUtils.hasText(oldPath)) {
            storageService.delete(oldPath);
        }

        sysAuditLogService.record("system", "RESET_LOGO", "sys_config", "branding.logo",
                Map.of("action", "reset"), "SUCCESS", null);
        return getBranding();
    }

    @Override
    public LogoFileContext loadLogoFile() {
        Map<String, String> map = loadConfigMap();
        String relativePath = map.getOrDefault(KEY_LOGO_PATH, "");
        if (!StringUtils.hasText(relativePath)) {
            return null;
        }
        Path path;
        try {
            path = storageService.resolvePath(relativePath);
        } catch (BusinessException e) {
            log.warn("系统 Logo 路径非法: {}", relativePath);
            return null;
        }
        if (!Files.isRegularFile(path)) {
            return null;
        }
        String storedMime = map.getOrDefault(KEY_LOGO_MIME, "");
        String safeMime = EXT_MIME_MAP.containsValue(storedMime)
                ? storedMime
                : EXT_MIME_MAP.getOrDefault(extractExtension(relativePath), "application/octet-stream");
        return new LogoFileContext(path, safeMime);
    }

    private Map<String, String> loadConfigMap() {
        List<SysConfig> rows = sysConfigMapper.selectList(
                new LambdaQueryWrapper<SysConfig>().in(SysConfig::getConfigKey, BRANDING_KEYS));
        Map<String, String> map = new HashMap<>();
        for (SysConfig row : rows) {
            map.put(row.getConfigKey(), row.getConfigValue() == null ? "" : row.getConfigValue());
        }
        return map;
    }

    private void upsertConfig(String key, String value, String remark) {
        SysConfig existing = sysConfigMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key));
        if (existing == null) {
            SysConfig record = new SysConfig();
            record.setConfigKey(key);
            record.setConfigValue(value);
            record.setRemark(remark);
            sysConfigMapper.insert(record);
        } else {
            existing.setConfigValue(value);
            sysConfigMapper.updateById(existing);
        }
    }

    private SystemBrandingVO buildVO(Map<String, String> map) {
        String appName = map.getOrDefault(KEY_APP_NAME, "");
        if (!StringUtils.hasText(appName)) {
            appName = DEFAULT_APP_NAME;
        }
        String logoText = map.getOrDefault(KEY_LOGO_TEXT, "");
        if (!StringUtils.hasText(logoText)) {
            logoText = StringUtils.hasText(map.get(KEY_APP_NAME)) ? appName : DEFAULT_LOGO_TEXT;
        }
        String copyright = map.containsKey(KEY_COPYRIGHT) ? map.get(KEY_COPYRIGHT) : DEFAULT_COPYRIGHT;
        String logoPath = map.getOrDefault(KEY_LOGO_PATH, "");
        String logoVersion = map.getOrDefault(KEY_LOGO_VERSION, "");
        boolean hasCustomLogo = StringUtils.hasText(logoPath);

        SystemBrandingVO vo = new SystemBrandingVO();
        vo.setAppName(appName);
        vo.setLogoText(logoText);
        vo.setCopyright(copyright);
        vo.setHasCustomLogo(hasCustomLogo);
        if (hasCustomLogo) {
            vo.setLogoUrl(StringUtils.hasText(logoVersion)
                    ? "/api/system/branding/logo?v=" + logoVersion
                    : "/api/system/branding/logo");
        } else {
            vo.setLogoUrl("");
        }
        return vo;
    }

    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private void validateImageContent(String ext, byte[] content) {
        switch (ext) {
            case "png" -> {
                if (content.length < 8
                        || (content[0] & 0xFF) != 0x89 || content[1] != 0x50
                        || content[2] != 0x4E || content[3] != 0x47
                        || content[4] != 0x0D || content[5] != 0x0A
                        || content[6] != 0x1A || content[7] != 0x0A) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 PNG 图片");
                }
            }
            case "jpg", "jpeg" -> {
                if (content.length < 3
                        || (content[0] & 0xFF) != 0xFF
                        || (content[1] & 0xFF) != 0xD8
                        || (content[2] & 0xFF) != 0xFF) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 JPEG 图片");
                }
            }
            case "gif" -> {
                if (content.length < 4
                        || content[0] != 'G' || content[1] != 'I'
                        || content[2] != 'F' || content[3] != '8') {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 GIF 图片");
                }
            }
            case "webp" -> {
                if (content.length < 12
                        || content[0] != 'R' || content[1] != 'I' || content[2] != 'F' || content[3] != 'F'
                        || content[8] != 'W' || content[9] != 'E' || content[10] != 'B' || content[11] != 'P') {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 WebP 图片");
                }
            }
            case "ico" -> {
                if (content.length < 4
                        || content[0] != 0x00 || content[1] != 0x00
                        || content[2] != 0x01 || content[3] != 0x00) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 ICO 图标");
                }
            }
            case "svg" -> {
                String text = new String(content, StandardCharsets.UTF_8);
                String lower = text.toLowerCase(Locale.ROOT);
                if (!lower.contains("<svg")) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "文件内容不是有效的 SVG 图片");
                }
                if (SVG_SCRIPT_PATTERN.matcher(text).find()
                        || SVG_EVENT_PATTERN.matcher(text).find()
                        || SVG_JS_URI_PATTERN.matcher(text).find()) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "SVG 图片包含不安全脚本或事件属性，已拒绝上传");
                }
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的图片格式");
        }
    }
}
