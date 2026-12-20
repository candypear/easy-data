package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.easydata.entity.DataExportRecord;
import com.easydata.mapper.ArchivePreviewSnapshotMapper;
import com.easydata.mapper.DataDownloadLogMapper;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.pipeline.MaskPresetCatalog;
import com.easydata.security.DataScopeService;
import com.easydata.service.DataDownloadLogService;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.WorkflowEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 过期物理导出文件定时清理单测（验证删除物理文件并置 EXPIRED，同时绝不删除预览快照）
 *
 * @author wzq
 * @date 2026-12-20
 */
class ArchiveCleanupAndAuditTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), DataExportRecord.class);
    }

    @Test
    void cleanupExpiredPhysicalFilesShouldDeleteFileAndPreserveSnapshot() throws Exception {
        DataExportRecordMapper exportMapper = Mockito.mock(DataExportRecordMapper.class);
        ArchivePreviewSnapshotMapper snapMapper = Mockito.mock(ArchivePreviewSnapshotMapper.class);

        Path expFile = tempDir.resolve("202612/expired_1.xlsx");
        Files.createDirectories(expFile.getParent());
        Files.writeString(expFile, "dummy-xlsx");

        DataExportRecord expiredRec = new DataExportRecord();
        expiredRec.setId(99L);
        expiredRec.setFilePath("202612/expired_1.xlsx");
        expiredRec.setReleaseStatus("RELEASED");
        expiredRec.setExpireTime(LocalDateTime.now().minusDays(1));

        when(exportMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(expiredRec));

        ArchiveServiceImpl service = new ArchiveServiceImpl(
                exportMapper,
                snapMapper,
                Mockito.mock(DataDownloadLogMapper.class),
                Mockito.mock(DataDownloadLogService.class),
                Mockito.mock(DataRequestMapper.class),
                Mockito.mock(DsDatasourceMapper.class),
                Mockito.mock(SysUserMapper.class),
                Mockito.mock(SysDeptMapper.class),
                Mockito.mock(WfInstanceMapper.class),
                Mockito.mock(WfTaskMapper.class),
                Mockito.mock(DataScopeService.class),
                Mockito.mock(WorkflowEngineService.class),
                new MaskPresetCatalog("salt"),
                Mockito.mock(SysAuditLogService.class),
                new ObjectMapper(),
                tempDir.toString()
        );

        int cleaned = service.cleanupExpiredPhysicalFiles();
        assertEquals(1, cleaned);
        assertFalse(Files.exists(expFile), "Expired physical export file must be deleted");
        verify(exportMapper).update(isNull(), any(LambdaUpdateWrapper.class));
        // 严禁删除前 100 行脱敏预览快照
        verify(snapMapper, never()).delete(any());
        verify(snapMapper, never()).deleteById(any());
    }
}
