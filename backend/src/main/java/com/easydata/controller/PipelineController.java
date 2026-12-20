package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.PipelineExportJobDTO;
import com.easydata.dto.PipelinePreviewDTO;
import com.easydata.service.PipelineService;
import com.easydata.vo.ExportJobVO;
import com.easydata.vo.MaskPresetVO;
import com.easydata.vo.PipelinePreviewVO;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 嵌入式 DuckDB 二次加工 Pipeline 与异步导出接口（无加工模板）
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/pipelines")
public class PipelineController {

    private final PipelineService pipelineService;

    public PipelineController(PipelineService pipelineService) {
        this.pipelineService = pipelineService;
    }

    /**
     * 基于锁定 SQL 与 steps[] 执行同源 DuckDB 在线预览（<= 1,000 行）
     */
    @PostMapping("/preview")
    @PreAuthorize("@perm.has('export:task:execute')")
    public Result<PipelinePreviewVO> preview(@Valid @RequestBody PipelinePreviewDTO dto) {
        return Result.success(pipelineService.preview(dto));
    }

    /**
     * 提交全量异步 DuckDB 二次加工导出任务（含敏感漏脱敏强检与豁免审计留痕）
     */
    @PostMapping("/export-jobs")
    @PreAuthorize("@perm.has('export:task:deliver')")
    public Result<ExportJobVO> submitExportJob(@Valid @RequestBody PipelineExportJobDTO dto) {
        return Result.success(pipelineService.submitExportJob(dto));
    }

    /**
     * 轮询异步导出任务进度与结果
     */
    @GetMapping("/export-jobs/{exportRecordId}")
    @PreAuthorize("@perm.has('export:task:list')")
    public Result<ExportJobVO> getExportJob(@PathVariable Long exportRecordId) {
        return Result.success(pipelineService.getExportJob(exportRecordId));
    }

    /**
     * SSE 实时推送导出任务进度（替代轮询）
     */
    @GetMapping(value = "/export-jobs/{exportRecordId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("@perm.has('export:task:list')")
    public SseEmitter streamExportJob(@PathVariable Long exportRecordId) {
        return pipelineService.streamExportJob(exportRecordId);
    }

    /**
     * 获取系统内置医院 PII 脱敏预设清单
     */
    @GetMapping("/mask-presets")
    @PreAuthorize("@perm.has('export:task:execute')")
    public Result<List<MaskPresetVO>> listMaskPresets() {
        return Result.success(pipelineService.listMaskPresets());
    }
}
