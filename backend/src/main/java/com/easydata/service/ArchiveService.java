package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.ArchiveSensitivePreviewDTO;
import com.easydata.entity.DataExportRecord;
import com.easydata.vo.ArchivePreviewVO;
import com.easydata.vo.ArchiveRecordVO;

import java.nio.file.Path;

/**
 * 归档查询中心与受控下载服务接口（主键统一为 data_export_record.id）
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface ArchiveService {

    IPage<ArchiveRecordVO> pageArchives(Page<ArchiveRecordVO> page,
                                        String keyword,
                                        String sqlKeyword,
                                        Long deptId,
                                        Long datasourceId,
                                        Boolean hasExempt,
                                        String releaseStatus);

    ArchiveRecordVO getArchiveDetail(Long id);

    ArchivePreviewVO previewSnapshot(Long id);

    ArchivePreviewVO previewSensitivePlain(Long id, ArchiveSensitivePreviewDTO dto);

    DownloadArchiveContext prepareDownload(Long id);

    void manualArchive(Long id);

    /**
     * 定时清理已过期的物理导出文件（保留 SQL、Pipeline 快照与前 100 行脱敏快照）
     *
     * @return 本次清理的物理文件数量
     */
    int cleanupExpiredPhysicalFiles();

    record DownloadArchiveContext(DataExportRecord record, Path physicalPath, String downloadFileName) {
    }
}
