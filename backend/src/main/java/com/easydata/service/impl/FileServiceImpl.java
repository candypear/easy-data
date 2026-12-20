package com.easydata.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.entity.DataRequestAttach;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataRequestAttachMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.FileService;
import com.easydata.service.SysAuditLogService;
import com.easydata.storage.StorageService;
import com.easydata.vo.FileUploadVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

/**
 * 通用受控文件上传与鉴权下载服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class FileServiceImpl extends ServiceImpl<DataRequestAttachMapper, DataRequestAttach> implements FileService {

    private static final long MAX_UPLOAD_BYTES = 50L * 1024 * 1024;
    private static final Set<String> FORBIDDEN_EXTS = Set.of(
            ".exe", ".bat", ".cmd", ".sh", ".ps1", ".jsp", ".jspx", ".php", ".dll", ".so");

    private final StorageService storageService;
    private final SysAuditLogService sysAuditLogService;

    public FileServiceImpl(StorageService storageService,
                           SysAuditLogService sysAuditLogService) {
        this.storageService = storageService;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileUploadVO uploadFile(MultipartFile file, Long requestId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new BusinessException("单个文件大小不能超过 50MB");
        }
        String originalFilename = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename().trim()
                : "unnamed";
        int dotIdx = originalFilename.lastIndexOf('.');
        if (dotIdx >= 0) {
            String ext = originalFilename.substring(dotIdx).toLowerCase();
            if (FORBIDDEN_EXTS.contains(ext)) {
                throw new BusinessException("禁止上传可执行脚本文件：" + ext);
            }
        }

        StorageService.StoredFileInfo stored;
        try {
            stored = storageService.store("uploads", originalFilename, file.getInputStream());
        } catch (IOException e) {
            throw new BusinessException("文件保存失败");
        }

        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequestAttach attach = new DataRequestAttach();
        attach.setRequestId(requestId == null ? 0L : requestId);
        attach.setFileName(originalFilename);
        attach.setFilePath(stored.getRelativePath());
        attach.setFileSize(stored.getSize());
        attach.setMimeType(StringUtils.hasText(file.getContentType()) ? file.getContentType() : "application/octet-stream");
        attach.setSha256(stored.getSha256());
        attach.setUploaderId(loginUser.getUserId());
        save(attach);

        sysAuditLogService.record("FILE", "UPLOAD", "ATTACH", String.valueOf(attach.getId()),
                Map.of("fileName", originalFilename, "size", stored.getSize(), "requestId", attach.getRequestId()),
                "SUCCESS", null);

        FileUploadVO vo = new FileUploadVO();
        vo.setId(attach.getId());
        vo.setUrl("/api/files/" + attach.getId() + "/download");
        vo.setName(attach.getFileName());
        vo.setSize(attach.getFileSize());
        vo.setSha256(attach.getSha256());
        return vo;
    }

    @Override
    public DownloadFileContext prepareDownload(Long id) {
        DataRequestAttach attach = getById(id);
        if (attach == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "附件不存在");
        }
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        // 权限校验：上传人本人、超级管理员、或具备审批/导出/审计/查看申请权限的用户可访问受控附件
        boolean allowed = loginUser.isSuperAdmin()
                || loginUser.getUserId().equals(attach.getUploaderId())
                || loginUser.hasPermission("workflow:task:approve")
                || loginUser.hasPermission("export:task:list")
                || loginUser.hasPermission("archive:record:view")
                || loginUser.hasPermission("audit:log:list")
                || (Long.valueOf(0L).equals(attach.getRequestId()) && attach.getMimeType() != null && attach.getMimeType().startsWith("image/"));
        if (!allowed) {
            sysAuditLogService.record("FILE", "DOWNLOAD", "ATTACH", String.valueOf(id),
                    Map.of("fileName", attach.getFileName()), "DENIED", "无权下载该附件");
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权下载该附件");
        }
        Path path = storageService.resolvePath(attach.getFilePath());
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "附件物理文件不存在或已清理");
        }
        return new DownloadFileContext(attach, path);
    }
}
