package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.ArchiveSensitivePreviewDTO;
import com.easydata.service.ArchiveService;
import com.easydata.vo.ArchivePreviewVO;
import com.easydata.vo.ArchiveRecordVO;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * 归档查询中心接口（路径参数 {id} 统一为 data_export_record.id）
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/archives")
public class ArchiveController {

    private final ArchiveService archiveService;

    public ArchiveController(ArchiveService archiveService) {
        this.archiveService = archiveService;
    }

    /**
     * 归档查询中心分页列表（受数据权限隔离，支持 SQL 关键词/表名检索）
     */
    @GetMapping
    @PreAuthorize("@perm.has('archive:record:list')")
    public Result<IPage<ArchiveRecordVO>> page(
            Page<ArchiveRecordVO> page,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sqlKeyword", required = false) String sqlKeyword,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "datasourceId", required = false) Long datasourceId,
            @RequestParam(value = "hasExempt", required = false) Boolean hasExempt,
            @RequestParam(value = "releaseStatus", required = false) String releaseStatus) {
        return Result.success(archiveService.pageArchives(
                page, keyword, sqlKeyword, deptId, datasourceId, hasExempt, releaseStatus));
    }

    /**
     * 归档详情（含审批轨迹、原始 SQL、Pipeline 快照、敏感豁免审计与下载日志）
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('archive:record:view')")
    public Result<ArchiveRecordVO> detail(@PathVariable Long id) {
        return Result.success(archiveService.getArchiveDetail(id));
    }

    /**
     * 读取前 100 行脱敏快照（敏感明文默认二次遮蔽）
     */
    @GetMapping("/{id}/preview")
    @PreAuthorize("@perm.has('archive:record:preview')")
    public Result<ArchivePreviewVO> preview(@PathVariable Long id) {
        return Result.success(archiveService.previewSnapshot(id));
    }

    /**
     * 专项审计角色填写查看理由后临时查看明文快照（全量记审计日志）
     */
    @PostMapping("/{id}/preview-sensitive")
    @PreAuthorize("@perm.has('archive:record:view_sensitive')")
    public Result<ArchivePreviewVO> previewSensitive(@PathVariable Long id,
                                                     @Valid @RequestBody ArchiveSensitivePreviewDTO dto) {
        return Result.success(archiveService.previewSensitivePlain(id, dto));
    }

    /**
     * 鉴权流式下载导出文件（校验权限、RELEASED 状态、有效期、下载上限，成功与拒绝均写 data_download_log）
     */
    @GetMapping("/{id}/download")
    @PreAuthorize("@perm.has('archive:record:download')")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        ArchiveService.DownloadArchiveContext ctx = archiveService.prepareDownload(id);
        Resource resource = new FileSystemResource(ctx.physicalPath());
        MediaType mediaType = "CSV".equalsIgnoreCase(ctx.record().getFileFormat())
                ? MediaType.parseMediaType("text/csv; charset=UTF-8")
                : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(ctx.downloadFileName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(resource);
    }

    /**
     * 手动触发工单归档
     */
    @PostMapping("/{id}/archive")
    @PreAuthorize("@perm.has('export:task:archive')")
    public Result<Void> archive(@PathVariable Long id) {
        archiveService.manualArchive(id);
        return Result.success();
    }
}
