package com.easydata.service;

import com.easydata.dto.PipelineExportJobDTO;
import com.easydata.dto.PipelinePreviewDTO;
import com.easydata.vo.ExportJobVO;
import com.easydata.vo.MaskPresetVO;
import com.easydata.vo.PipelinePreviewVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 二次加工 Pipeline 与异步 DuckDB 导出服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface PipelineService {

    PipelinePreviewVO preview(PipelinePreviewDTO dto);

    ExportJobVO submitExportJob(PipelineExportJobDTO dto);

    ExportJobVO getExportJob(Long exportRecordId);

    SseEmitter streamExportJob(Long exportRecordId);

    List<MaskPresetVO> listMaskPresets();
}
