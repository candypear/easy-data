package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.ResultCode;
import com.easydata.dto.ArchiveSensitivePreviewDTO;
import com.easydata.entity.ArchivePreviewSnapshot;
import com.easydata.entity.DataDownloadLog;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.ArchivePreviewSnapshotMapper;
import com.easydata.mapper.DataDownloadLogMapper;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.pipeline.ColumnSchema;
import com.easydata.pipeline.MaskPresetCatalog;
import com.easydata.security.DataScopeService;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.ArchiveService;
import com.easydata.service.DataDownloadLogService;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.ArchivePreviewVO;
import com.easydata.vo.ArchiveRecordVO;
import com.easydata.vo.DataDownloadLogVO;
import com.easydata.vo.SensitiveWarningVO;
import com.easydata.workflow.FlowNode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 归档查询中心、敏感明文审计查看、受控下载与过期文件定时清理服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class ArchiveServiceImpl implements ArchiveService {

    private static final Logger log = LoggerFactory.getLogger(ArchiveServiceImpl.class);

    private final DataExportRecordMapper exportRecordMapper;
    private final ArchivePreviewSnapshotMapper snapshotMapper;
    private final DataDownloadLogMapper downloadLogMapper;
    private final DataDownloadLogService downloadLogService;
    private final DataRequestMapper dataRequestMapper;
    private final DsDatasourceMapper dsDatasourceMapper;
    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;
    private final WfInstanceMapper wfInstanceMapper;
    private final WfTaskMapper wfTaskMapper;
    private final DataScopeService dataScopeService;
    private final WorkflowEngineService workflowEngineService;
    private final MaskPresetCatalog maskPresetCatalog;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;
    private final Path exportsBaseDir;

    public ArchiveServiceImpl(DataExportRecordMapper exportRecordMapper,
                              ArchivePreviewSnapshotMapper snapshotMapper,
                              DataDownloadLogMapper downloadLogMapper,
                              DataDownloadLogService downloadLogService,
                              DataRequestMapper dataRequestMapper,
                              DsDatasourceMapper dsDatasourceMapper,
                              SysUserMapper sysUserMapper,
                              SysDeptMapper sysDeptMapper,
                              WfInstanceMapper wfInstanceMapper,
                              WfTaskMapper wfTaskMapper,
                              DataScopeService dataScopeService,
                              WorkflowEngineService workflowEngineService,
                              MaskPresetCatalog maskPresetCatalog,
                              SysAuditLogService sysAuditLogService,
                              ObjectMapper objectMapper,
                              @Value("${easydata.storage.exports-dir:./data/exports}") String exportsDir) {
        this.exportRecordMapper = exportRecordMapper;
        this.snapshotMapper = snapshotMapper;
        this.downloadLogMapper = downloadLogMapper;
        this.downloadLogService = downloadLogService;
        this.dataRequestMapper = dataRequestMapper;
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.wfInstanceMapper = wfInstanceMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.dataScopeService = dataScopeService;
        this.workflowEngineService = workflowEngineService;
        this.maskPresetCatalog = maskPresetCatalog;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
        this.exportsBaseDir = Paths.get(exportsDir).toAbsolutePath().normalize();
    }

    @Override
    public IPage<ArchiveRecordVO> pageArchives(Page<ArchiveRecordVO> page,
                                               String keyword,
                                               String sqlKeyword,
                                               Long deptId,
                                               Long datasourceId,
                                               Boolean hasExempt,
                                               String releaseStatus) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataScopeService.DataScope scope = dataScopeService.resolve(loginUser);

        LambdaQueryWrapper<DataExportRecord> wrapper = new LambdaQueryWrapper<DataExportRecord>()
                .eq(DataExportRecord::getJobStatus, "SUCCESS");
        if (datasourceId != null) {
            wrapper.eq(DataExportRecord::getDatasourceId, datasourceId);
        }
        if (StringUtils.hasText(releaseStatus)) {
            wrapper.eq(DataExportRecord::getReleaseStatus, releaseStatus.trim().toUpperCase());
        }
        if (Boolean.TRUE.equals(hasExempt)) {
            wrapper.isNotNull(DataExportRecord::getExemptReason);
        } else if (Boolean.FALSE.equals(hasExempt)) {
            wrapper.isNull(DataExportRecord::getExemptReason);
        }
        if (StringUtils.hasText(sqlKeyword)) {
            wrapper.like(DataExportRecord::getSqlText, sqlKeyword.trim());
        }
        wrapper.orderByDesc(DataExportRecord::getId);

        List<DataExportRecord> rawList = exportRecordMapper.selectList(wrapper);
        List<ArchiveRecordVO> enriched = enrichRecords(rawList);

        // 按 5 档数据权限 + 导出执行人归属 + 关键词/科室筛选
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : null;
        List<ArchiveRecordVO> filtered = enriched.stream().filter(vo -> {
            if (!scope.isAll()
                    && !scope.canAccess(vo.getApplicantId(), vo.getDeptId())
                    && !Objects.equals(vo.getOperatorId(), loginUser.getUserId())) {
                return false;
            }
            if (deptId != null && !Objects.equals(deptId, vo.getDeptId())) {
                return false;
            }
            if (kw != null) {
                boolean hit = containsIgnoreCase(vo.getRequestNo(), kw)
                        || containsIgnoreCase(vo.getRequestTitle(), kw)
                        || containsIgnoreCase(vo.getSqlText(), kw)
                        || containsIgnoreCase(vo.getDatasourceName(), kw)
                        || containsIgnoreCase(vo.getApplicantName(), kw);
                if (!hit) {
                    return false;
                }
            }
            return true;
        }).toList();

        long current = Math.max(1, page.getCurrent());
        long size = Math.max(1, page.getSize());
        int total = filtered.size();
        int from = (int) Math.min((current - 1) * size, total);
        int to = (int) Math.min(from + size, total);

        Page<ArchiveRecordVO> result = new Page<>(current, size, total);
        result.setRecords(filtered.subList(from, to));
        return result;
    }

    @Override
    public ArchiveRecordVO getArchiveDetail(Long id) {
        DataExportRecord rec = requireExportRecord(id);
        DataRequest req = dataRequestMapper.selectById(rec.getRequestId());
        checkViewAccess(rec, req);

        ArchiveRecordVO vo = enrichRecords(List.of(rec)).get(0);
        vo.setTimeline(workflowEngineService.getTimelineByRequestId(rec.getRequestId()));

        List<DataDownloadLog> dlLogs = downloadLogMapper.selectList(new LambdaQueryWrapper<DataDownloadLog>()
                .eq(DataDownloadLog::getExportRecordId, id)
                .orderByDesc(DataDownloadLog::getId)
                .last("LIMIT 50"));
        Set<Long> uids = dlLogs.stream().map(DataDownloadLog::getDownloaderId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(uids);
        List<DataDownloadLogVO> dlVos = new ArrayList<>(dlLogs.size());
        for (DataDownloadLog dl : dlLogs) {
            DataDownloadLogVO d = new DataDownloadLogVO();
            d.setId(dl.getId());
            d.setExportRecordId(dl.getExportRecordId());
            d.setRequestNo(vo.getRequestNo());
            d.setRequestTitle(vo.getRequestTitle());
            d.setDownloaderId(dl.getDownloaderId());
            d.setDownloaderName(userNames.getOrDefault(dl.getDownloaderId(), "用户#" + dl.getDownloaderId()));
            d.setDownloadTime(dl.getDownloadTime());
            d.setClientIp(dl.getClientIp());
            d.setFileSha256(dl.getFileSha256());
            d.setResult(dl.getResult());
            d.setDenyReason(dl.getDenyReason());
            dlVos.add(d);
        }
        vo.setDownloadLogs(dlVos);
        return vo;
    }

    @Override
    public ArchivePreviewVO previewSnapshot(Long id) {
        DataExportRecord rec = requireExportRecord(id);
        DataRequest req = dataRequestMapper.selectById(rec.getRequestId());
        checkViewAccess(rec, req);

        ArchivePreviewSnapshot snap = requireSnapshot(id);
        boolean isPlain = Integer.valueOf(1).equals(snap.getIsSensitivePlain());
        // 普通预览：若快照标记含敏感明文，默认对未脱敏列强制二次遮蔽，须通过 preview-sensitive 审计接口查看原文
        return buildPreviewVO(rec, snap, isPlain);
    }

    @Override
    public ArchivePreviewVO previewSensitivePlain(Long id, ArchiveSensitivePreviewDTO dto) {
        DataExportRecord rec = requireExportRecord(id);
        ArchivePreviewSnapshot snap = requireSnapshot(id);

        sysAuditLogService.record("ARCHIVE", "VIEW_SENSITIVE_PREVIEW", "data_export_record",
                String.valueOf(id),
                "专项审计查看敏感明文快照，理由：" + dto.getReason().trim(),
                "SUCCESS", null);

        return buildPreviewVO(rec, snap, false);
    }

    @Override
    public DownloadArchiveContext prepareDownload(Long id) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String clientIp = SecurityUtils.getClientIp();

        DataExportRecord rec = exportRecordMapper.selectById(id);
        if (rec == null || !"SUCCESS".equalsIgnoreCase(rec.getJobStatus())) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, null,
                    "DENIED", "归档导出记录不存在或未生成成功");
            throw new BusinessException(ResultCode.NOT_FOUND, "归档导出记录不存在或尚未生成");
        }
        DataRequest req = dataRequestMapper.selectById(rec.getRequestId());

        // 1. 权限校验
        if (!hasViewAccess(loginUser, rec, req)) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "越权下载：当前用户无权访问该工单导出文件");
            throw new BusinessException(ResultCode.FORBIDDEN, "无权下载该归档文件");
        }

        // 2. 释放状态校验（严防 PENDING_REVIEW 文件被提前下载）
        if ("PENDING_REVIEW".equalsIgnoreCase(rec.getReleaseStatus())) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "文件处于安全复核待释放状态（PENDING_REVIEW），禁止提前下载");
            throw new BusinessException(ResultCode.FORBIDDEN, "导出文件正在等待安全复核放行，暂不可下载");
        }
        if ("EXPIRED".equalsIgnoreCase(rec.getReleaseStatus()) || !StringUtils.hasText(rec.getFilePath())) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "物理导出文件已过期清理（仍可在线查看 SQL 与前 100 行脱敏快照）");
            throw new BusinessException(ResultCode.PARAM_ERROR, "物理导出文件已过期清理，请查看归档脱敏快照或重新发起提数");
        }

        // 3. 有效期校验
        if (rec.getExpireTime() != null && rec.getExpireTime().isBefore(LocalDateTime.now())) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "文件已超过下载有效期：" + rec.getExpireTime());
            throw new BusinessException(ResultCode.PARAM_ERROR, "导出文件已超过有效期，无法下载");
        }

        // 4. 下载次数上限校验
        int currentCount = rec.getDownloadCount() == null ? 0 : rec.getDownloadCount();
        int maxCount = rec.getMaxDownloads() == null ? 10 : rec.getMaxDownloads();
        if (maxCount > 0 && currentCount >= maxCount) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "已达到最大下载次数上限（" + maxCount + " 次）");
            throw new BusinessException(ResultCode.PARAM_ERROR, "该文件已达到最大下载次数上限（" + maxCount + " 次）");
        }

        // 5. 物理文件存在与目录穿越校验
        Path physicalPath = exportsBaseDir.resolve(rec.getFilePath()).normalize();
        if (!physicalPath.startsWith(exportsBaseDir) || !Files.exists(physicalPath) || !Files.isRegularFile(physicalPath)) {
            downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                    "DENIED", "受控目录中未找到物理导出文件");
            throw new BusinessException(ResultCode.NOT_FOUND, "物理导出文件不存在或已被清理");
        }

        // 原子递增下载次数 + 写 SUCCESS 下载审计日志
        exportRecordMapper.update(null, new LambdaUpdateWrapper<DataExportRecord>()
                .eq(DataExportRecord::getId, id)
                .setSql("download_count = download_count + 1"));
        downloadLogService.recordIndependent(id, loginUser.getUserId(), clientIp, rec.getFileSha256(),
                "SUCCESS", null);

        String ext = "CSV".equalsIgnoreCase(rec.getFileFormat()) ? ".csv" : ".xlsx";
        String baseName = (req != null && StringUtils.hasText(req.getRequestNo()))
                ? req.getRequestNo() + "_export_" + id : ("export_" + id);
        return new DownloadArchiveContext(rec, physicalPath, baseName + ext);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualArchive(Long id) {
        DataExportRecord rec = requireExportRecord(id);
        DataRequest req = dataRequestMapper.selectById(rec.getRequestId());
        if (req == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "关联工单不存在");
        }

        // 若该工单关联流程无未完成的 EXPORT 节点任务，则将工单整体归档
        WfInstance inst = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, req.getId()));
        if (inst != null) {
            long pendingExports = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                    .eq(WfTask::getInstanceId, inst.getId())
                    .eq(WfTask::getNodeType, FlowNode.TYPE_EXPORT)
                    .in(WfTask::getStatus, List.of("PENDING", "WAITING")));
            if (pendingExports > 0) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "该工单仍有未完成的导出任务节点，暂不可归档");
            }
        }

        req.setStatus("ARCHIVED");
        req.setArchivedAt(LocalDateTime.now());
        dataRequestMapper.updateById(req);

        sysAuditLogService.record("ARCHIVE", "MANUAL_ARCHIVE", "data_export_record",
                String.valueOf(id), "手动归档导出记录并联动工单 " + req.getRequestNo() + " 置为 ARCHIVED",
                "SUCCESS", null);
    }

    @Override
    @Scheduled(cron = "0 0 2 * * ?")
    public int cleanupExpiredPhysicalFiles() {
        LocalDateTime now = LocalDateTime.now();
        List<DataExportRecord> expired = exportRecordMapper.selectList(
                new LambdaQueryWrapper<DataExportRecord>()
                        .ne(DataExportRecord::getReleaseStatus, "EXPIRED")
                        .isNotNull(DataExportRecord::getExpireTime)
                        .lt(DataExportRecord::getExpireTime, now));
        int cleaned = 0;
        for (DataExportRecord rec : expired) {
            if (StringUtils.hasText(rec.getFilePath())) {
                Path p = exportsBaseDir.resolve(rec.getFilePath()).normalize();
                if (p.startsWith(exportsBaseDir)) {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception e) {
                        log.warn("清理过期导出物理文件失败 exportId={} path={}: {}", rec.getId(), p, e.getMessage());
                    }
                }
            }
            // 仅清理物理文件与 file_path，永久保留 sql_text、pipeline_steps_json 与 archive_preview_snapshot！
            exportRecordMapper.update(null, new LambdaUpdateWrapper<DataExportRecord>()
                    .eq(DataExportRecord::getId, rec.getId())
                    .set(DataExportRecord::getFilePath, null)
                    .set(DataExportRecord::getReleaseStatus, "EXPIRED"));
            cleaned++;
        }
        if (cleaned > 0) {
            log.info("定时任务已清理 {} 份过期导出物理文件（SQL 与前 100 行脱敏快照已完整保留）", cleaned);
        }
        return cleaned;
    }

    private ArchivePreviewVO buildPreviewVO(DataExportRecord rec, ArchivePreviewSnapshot snap, boolean applyDoubleMask) {
        List<ColumnSchema> cols = parseColumns(snap.getColumnsJson());
        List<Map<String, Object>> rows = parseRows(snap.getRowsJson());

        if (applyDoubleMask && !rows.isEmpty()) {
            Set<String> unmaskedColNames = cols.stream()
                    .filter(c -> !c.isMasked())
                    .map(ColumnSchema::getName)
                    .collect(Collectors.toSet());
            List<Map<String, Object>> maskedRows = new ArrayList<>(rows.size());
            for (Map<String, Object> row : rows) {
                Map<String, Object> copy = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : row.entrySet()) {
                    if (unmaskedColNames.contains(entry.getKey())) {
                        copy.put(entry.getKey(), maskPresetCatalog.doubleMaskPlainValue(entry.getValue()));
                    } else {
                        copy.put(entry.getKey(), entry.getValue());
                    }
                }
                maskedRows.add(copy);
            }
            rows = maskedRows;
        }

        ArchivePreviewVO vo = new ArchivePreviewVO();
        vo.setExportRecordId(rec.getId());
        vo.setColumns(cols);
        vo.setRows(rows);
        vo.setRowCount(rows.size());
        vo.setSensitivePlain(Integer.valueOf(1).equals(snap.getIsSensitivePlain()));
        vo.setDoubleMasked(applyDoubleMask);
        vo.setFileExpired("EXPIRED".equalsIgnoreCase(rec.getReleaseStatus()) || !StringUtils.hasText(rec.getFilePath()));
        return vo;
    }

    private List<ArchiveRecordVO> enrichRecords(List<DataExportRecord> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> reqIds = list.stream().map(DataExportRecord::getRequestId).collect(Collectors.toSet());
        Set<Long> dsIds = list.stream().map(DataExportRecord::getDatasourceId).collect(Collectors.toSet());
        Set<Long> userIds = new HashSet<>();
        for (DataExportRecord r : list) {
            if (r.getOperatorId() != null) {
                userIds.add(r.getOperatorId());
            }
            if (r.getExemptOperatorId() != null) {
                userIds.add(r.getExemptOperatorId());
            }
        }

        Map<Long, DataRequest> reqMap = reqIds.isEmpty() ? Collections.emptyMap() :
                dataRequestMapper.selectBatchIds(reqIds).stream().collect(Collectors.toMap(DataRequest::getId, x -> x));
        Set<Long> deptIds = new HashSet<>();
        for (DataRequest r : reqMap.values()) {
            if (r.getApplicantId() != null) {
                userIds.add(r.getApplicantId());
            }
            if (r.getDeptId() != null) {
                deptIds.add(r.getDeptId());
            }
        }
        Map<Long, String> userNames = loadUserNames(userIds);
        Map<Long, String> deptNames = deptIds.isEmpty() ? Collections.emptyMap() :
                sysDeptMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(SysDept::getId, SysDept::getName, (a, b) -> a));
        Map<Long, String> dsNames = dsIds.isEmpty() ? Collections.emptyMap() :
                dsDatasourceMapper.selectBatchIds(dsIds).stream().collect(Collectors.toMap(DsDatasource::getId, DsDatasource::getName, (a, b) -> a));

        LocalDateTime now = LocalDateTime.now();
        List<ArchiveRecordVO> out = new ArrayList<>(list.size());
        for (DataExportRecord r : list) {
            ArchiveRecordVO vo = new ArchiveRecordVO();
            vo.setId(r.getId());
            vo.setRequestId(r.getRequestId());
            vo.setTaskId(r.getTaskId());
            vo.setNodeId(r.getNodeId());
            vo.setDatasourceId(r.getDatasourceId());
            vo.setDatasourceName(dsNames.get(r.getDatasourceId()));
            vo.setOperatorId(r.getOperatorId());
            vo.setOperatorName(userNames.get(r.getOperatorId()));
            vo.setSqlText(r.getSqlText());
            vo.setPipelineStepsJson(r.getPipelineStepsJson());
            vo.setRawRowCount(r.getRawRowCount());
            vo.setFinalRowCount(r.getFinalRowCount());
            vo.setFileFormat(r.getFileFormat());
            vo.setFileSize(r.getFileSize());
            vo.setFileSha256(r.getFileSha256());
            vo.setReleaseStatus(r.getReleaseStatus());
            vo.setExpireTime(r.getExpireTime());
            vo.setDownloadCount(r.getDownloadCount());
            vo.setMaxDownloads(r.getMaxDownloads());
            vo.setHasExempt(StringUtils.hasText(r.getExemptReason()));
            vo.setExemptReason(r.getExemptReason());
            vo.setExemptOperatorId(r.getExemptOperatorId());
            vo.setExemptOperatorName(r.getExemptOperatorId() != null ? userNames.get(r.getExemptOperatorId()) : null);
            vo.setExemptTime(r.getExemptTime());
            vo.setDurationMs(r.getDurationMs());
            vo.setCreateTime(r.getCreateTime());

            if (StringUtils.hasText(r.getSensitiveWarningsJson())) {
                try {
                    vo.setSensitiveWarnings(objectMapper.readValue(r.getSensitiveWarningsJson(),
                            new TypeReference<List<SensitiveWarningVO>>() {}));
                } catch (Exception ignored) {
                }
            }

            boolean expired = "EXPIRED".equalsIgnoreCase(r.getReleaseStatus())
                    || !StringUtils.hasText(r.getFilePath())
                    || (r.getExpireTime() != null && r.getExpireTime().isBefore(now));
            vo.setFileExpired(expired);
            int dlCnt = r.getDownloadCount() == null ? 0 : r.getDownloadCount();
            int maxDl = r.getMaxDownloads() == null ? 10 : r.getMaxDownloads();
            vo.setDownloadable("RELEASED".equalsIgnoreCase(r.getReleaseStatus()) && !expired && (maxDl <= 0 || dlCnt < maxDl));

            DataRequest req = reqMap.get(r.getRequestId());
            if (req != null) {
                vo.setRequestNo(req.getRequestNo());
                vo.setRequestTitle(req.getTitle());
                vo.setRequestStatus(req.getStatus());
                vo.setPurposeType(req.getPurposeType());
                vo.setSensitiveLevel(req.getSensitiveLevel());
                vo.setApplicantId(req.getApplicantId());
                vo.setApplicantName(userNames.get(req.getApplicantId()));
                vo.setDeptId(req.getDeptId());
                vo.setDeptName(deptNames.get(req.getDeptId()));
                vo.setArchivedAt(req.getArchivedAt());
            }
            out.add(vo);
        }
        return out;
    }

    private void checkViewAccess(DataExportRecord rec, DataRequest req) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        if (!hasViewAccess(loginUser, rec, req)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该归档记录");
        }
    }

    private boolean hasViewAccess(LoginUser loginUser, DataExportRecord rec, DataRequest req) {
        if (loginUser.isSuperAdmin() || Objects.equals(rec.getOperatorId(), loginUser.getUserId())) {
            return true;
        }
        DataScopeService.DataScope scope = dataScopeService.resolve(loginUser);
        if (req != null && scope.canAccess(req.getApplicantId(), req.getDeptId())) {
            return true;
        }
        return false;
    }

    private DataExportRecord requireExportRecord(Long id) {
        DataExportRecord rec = exportRecordMapper.selectById(id);
        if (rec == null || !"SUCCESS".equalsIgnoreCase(rec.getJobStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "归档导出记录不存在");
        }
        return rec;
    }

    private ArchivePreviewSnapshot requireSnapshot(Long exportRecordId) {
        ArchivePreviewSnapshot snap = snapshotMapper.selectOne(new LambdaQueryWrapper<ArchivePreviewSnapshot>()
                .eq(ArchivePreviewSnapshot::getExportRecordId, exportRecordId));
        if (snap == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该归档记录暂无前 100 行预览快照");
        }
        return snap;
    }

    private List<ColumnSchema> parseColumns(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<ColumnSchema>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> parseRows(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Map<Long, String> loadUserNames(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> valid = ids.stream().filter(id -> id != null && id > 0).toList();
        if (valid.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> map = new HashMap<>();
        for (SysUser u : sysUserMapper.selectBatchIds(valid)) {
            map.put(u.getId(), StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername());
        }
        return map;
    }

    private boolean containsIgnoreCase(String s, String kw) {
        return s != null && s.toLowerCase().contains(kw);
    }
}
