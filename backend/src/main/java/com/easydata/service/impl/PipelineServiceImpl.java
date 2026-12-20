package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.common.ResultCode;
import com.easydata.datasource.DatasourcePoolManager;
import com.easydata.dto.PipelineExportJobDTO;
import com.easydata.dto.PipelinePreviewDTO;
import com.easydata.entity.ArchivePreviewSnapshot;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.entity.SqlExecLog;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.ArchivePreviewSnapshotMapper;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.pipeline.DuckDbPipelineExecutor;
import com.easydata.pipeline.MaskPresetCatalog;
import com.easydata.pipeline.PipelineStep;
import com.easydata.pipeline.SensitiveColumnDetector;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.PipelineService;
import com.easydata.service.SqlExecLogService;
import com.easydata.service.SysAuditLogService;
import com.easydata.sqlguard.ReadOnlySqlGuard;
import com.easydata.vo.ExportJobVO;
import com.easydata.vo.MaskPresetVO;
import com.easydata.vo.PipelinePreviewVO;
import com.easydata.vo.SensitiveWarningVO;
import com.easydata.workflow.FlowNode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 二次加工 Pipeline 与全量异步 DuckDB 导出服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class PipelineServiceImpl implements PipelineService {

    private static final Logger log = LoggerFactory.getLogger(PipelineServiceImpl.class);
    private static final int MAX_PREVIEW_ROWS = 1000;
    private static final int MAX_EXPORT_ROWS = 500_000;
    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final WfTaskMapper wfTaskMapper;
    private final WfInstanceMapper wfInstanceMapper;
    private final DataRequestMapper dataRequestMapper;
    private final DsDatasourceMapper dsDatasourceMapper;
    private final DsJdbcDriverMapper dsJdbcDriverMapper;
    private final DataExportRecordMapper dataExportRecordMapper;
    private final ArchivePreviewSnapshotMapper snapshotMapper;
    private final DatasourcePoolManager poolManager;
    private final ReadOnlySqlGuard readOnlySqlGuard;
    private final DuckDbPipelineExecutor duckDbExecutor;
    private final SensitiveColumnDetector sensitiveDetector;
    private final MaskPresetCatalog maskPresetCatalog;
    private final SqlExecLogService sqlExecLogService;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;

    private final Path exportsBaseDir;
    private final int defaultExpireDays;
    private final int defaultDownloadLimit;
    private final ExecutorService exportWorkerPool;
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> sseEmitters = new ConcurrentHashMap<>();

    public PipelineServiceImpl(
            WfTaskMapper wfTaskMapper,
            WfInstanceMapper wfInstanceMapper,
            DataRequestMapper dataRequestMapper,
            DsDatasourceMapper dsDatasourceMapper,
            DsJdbcDriverMapper dsJdbcDriverMapper,
            DataExportRecordMapper dataExportRecordMapper,
            ArchivePreviewSnapshotMapper snapshotMapper,
            DatasourcePoolManager poolManager,
            ReadOnlySqlGuard readOnlySqlGuard,
            DuckDbPipelineExecutor duckDbExecutor,
            SensitiveColumnDetector sensitiveDetector,
            MaskPresetCatalog maskPresetCatalog,
            SqlExecLogService sqlExecLogService,
            SysAuditLogService sysAuditLogService,
            ObjectMapper objectMapper,
            @Value("${easydata.storage.exports-dir:./data/exports}") String exportsDir,
            @Value("${easydata.pipeline.default-archive-expire-days:30}") int defaultExpireDays,
            @Value("${easydata.pipeline.default-download-limit:10}") int defaultDownloadLimit,
            @Value("${easydata.pipeline.max-concurrent-jobs:2}") int maxConcurrentJobs) {
        this.wfTaskMapper = wfTaskMapper;
        this.wfInstanceMapper = wfInstanceMapper;
        this.dataRequestMapper = dataRequestMapper;
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.dsJdbcDriverMapper = dsJdbcDriverMapper;
        this.dataExportRecordMapper = dataExportRecordMapper;
        this.snapshotMapper = snapshotMapper;
        this.poolManager = poolManager;
        this.readOnlySqlGuard = readOnlySqlGuard;
        this.duckDbExecutor = duckDbExecutor;
        this.sensitiveDetector = sensitiveDetector;
        this.maskPresetCatalog = maskPresetCatalog;
        this.sqlExecLogService = sqlExecLogService;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
        this.exportsBaseDir = Paths.get(exportsDir).toAbsolutePath().normalize();
        this.defaultExpireDays = Math.max(1, defaultExpireDays);
        this.defaultDownloadLimit = Math.max(1, defaultDownloadLimit);
        this.exportWorkerPool = Executors.newFixedThreadPool(Math.max(2, maxConcurrentJobs + 1));
    }

    @PreDestroy
    public void shutdown() {
        exportWorkerPool.shutdownNow();
    }

    @Override
    public PipelinePreviewVO preview(PipelinePreviewDTO dto) {
        long startNs = System.nanoTime();
        LockedTaskContext ctx = requireLockedExportTask(dto.getTaskId());
        int limit = dto.getMaxRows() != null && dto.getMaxRows() > 0
                ? Math.min(dto.getMaxRows(), MAX_PREVIEW_ROWS) : MAX_PREVIEW_ROWS;

        DuckDbPipelineExecutor.PreviewExecutionResult execRes = runPreviewOnDuckDb(ctx, dto.getSteps(), limit);
        List<SensitiveWarningVO> warnings = execRes.errors().isEmpty()
                ? sensitiveDetector.detect(execRes.columns(), execRes.rows()) : Collections.emptyList();
        boolean exemptRequired = "MASKED".equalsIgnoreCase(ctx.request().getSensitiveLevel()) && !warnings.isEmpty();

        PipelinePreviewVO vo = new PipelinePreviewVO();
        vo.setColumns(execRes.columns());
        vo.setRows(execRes.rows());
        vo.setRawRowCount(execRes.rawRowCount());
        vo.setFinalRowCount(execRes.finalRowCount());
        vo.setTruncated(execRes.truncated());
        vo.setErrors(execRes.errors());
        vo.setOrderWarnings(execRes.orderWarnings());
        vo.setSensitiveWarnings(warnings);
        vo.setExemptRequired(exemptRequired);
        vo.setDurationMs((System.nanoTime() - startNs) / 1_000_000L);
        return vo;
    }

    @Override
    public ExportJobVO submitExportJob(PipelineExportJobDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String clientIp = SecurityUtils.getClientIp();
        LockedTaskContext ctx = requireLockedExportTask(dto.getTaskId());

        // 1. 权威预检（同源 DuckDB 跑前 100 行：校验算子引用错误 + 敏感列探测与豁免校验）
        DuckDbPipelineExecutor.PreviewExecutionResult precheck = runPreviewOnDuckDb(ctx, dto.getSteps(), 100);
        if (!precheck.errors().isEmpty()) {
            String errSummary = precheck.errors().stream()
                    .map(PipelinePreviewVO.StepError::getMessage)
                    .collect(Collectors.joining("；"));
            throw new BusinessException(ResultCode.PARAM_ERROR, "加工步骤存在失效列或配置错误，已阻断导出：" + errSummary);
        }

        List<SensitiveWarningVO> warnings = sensitiveDetector.detect(precheck.columns(), precheck.rows());
        boolean isMaskedReq = "MASKED".equalsIgnoreCase(ctx.request().getSensitiveLevel());
        String exemptReason = null;
        Long exemptOperatorId = null;
        LocalDateTime exemptTime = null;

        if (isMaskedReq && !warnings.isEmpty()) {
            String cols = warnings.stream().map(SensitiveWarningVO::getColumnName).collect(Collectors.joining("、"));
            if (!Boolean.TRUE.equals(dto.getConfirmExempt())
                    || !StringUtils.hasText(dto.getExemptReason())
                    || dto.getExemptReason().trim().length() < 10) {
                throw new BusinessException(ResultCode.PARAM_ERROR,
                        "检测到疑似敏感列未脱敏【" + cols + "】，请返回补充脱敏规则，或确认豁免并填写不少于 10 字的豁免理由");
            }
            exemptReason = dto.getExemptReason().trim();
            exemptOperatorId = loginUser.getUserId();
            exemptTime = LocalDateTime.now();
        }

        String fileFormat = StringUtils.hasText(dto.getFileFormat())
                ? dto.getFileFormat().trim().toUpperCase()
                : (StringUtils.hasText(ctx.request().getExportFormat()) ? ctx.request().getExportFormat().toUpperCase() : "XLSX");
        if (!"XLSX".equals(fileFormat) && !"CSV".equals(fileFormat)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅支持导出 XLSX 或 CSV 格式");
        }

        DataExportRecord record = new DataExportRecord();
        record.setRequestId(ctx.request().getId());
        record.setTaskId(ctx.task().getId());
        record.setNodeId(ctx.task().getNodeId());
        record.setDatasourceId(ctx.datasource().getId());
        record.setOperatorId(loginUser.getUserId());
        record.setSqlText(ctx.task().getLockedSqlText());
        record.setExecLogId(ctx.task().getLockedExecLogId());
        record.setPipelineStepsJson(toJson(dto.getSteps() != null ? dto.getSteps() : Collections.emptyList()));
        record.setRawRowCount(0);
        record.setFinalRowCount(0);
        record.setFileFormat(fileFormat);
        record.setFileSize(0L);
        record.setReleaseStatus("PENDING_REVIEW");
        record.setDownloadCount(0);
        record.setMaxDownloads(defaultDownloadLimit);
        record.setSensitiveWarningsJson(warnings.isEmpty() ? null : toJson(warnings));
        record.setExemptReason(exemptReason);
        record.setExemptOperatorId(exemptOperatorId);
        record.setExemptTime(exemptTime);
        record.setJobStatus("QUEUED");
        record.setProgressPct(0);
        record.setStageMsg("导出任务已提交，等待执行...");
        record.setDurationMs(0L);
        dataExportRecordMapper.insert(record);

        if (exemptReason != null) {
            sysAuditLogService.record("pipeline", "SENSITIVE_EXEMPT", "data_export_record",
                    String.valueOf(record.getId()),
                    "工单 " + ctx.request().getRequestNo() + " 敏感列漏脱敏豁免放行，理由：" + exemptReason,
                    "SUCCESS", null);
        }

        final Long exportRecordId = record.getId();
        final List<PipelineStep> stepsCopy = dto.getSteps() != null ? List.copyOf(dto.getSteps()) : Collections.emptyList();
        final boolean hasSensitivePlain = "PLAIN".equalsIgnoreCase(ctx.request().getSensitiveLevel()) || !warnings.isEmpty();

        exportWorkerPool.submit(() -> runAsyncExportJob(exportRecordId, ctx, stepsCopy, fileFormat,
                hasSensitivePlain, loginUser.getUserId(), clientIp));

        return toJobVO(record);
    }

    @Override
    public ExportJobVO getExportJob(Long exportRecordId) {
        DataExportRecord record = dataExportRecordMapper.selectById(exportRecordId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出任务记录不存在");
        }
        return toJobVO(record);
    }

    @Override
    public SseEmitter streamExportJob(Long exportRecordId) {
        DataExportRecord record = dataExportRecordMapper.selectById(exportRecordId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出任务记录不存在");
        }
        SseEmitter emitter = new SseEmitter(10 * 60 * 1000L);
        ExportJobVO current = toJobVO(record);
        try {
            emitter.send(SseEmitter.event().name("progress").data(current));
            if ("SUCCESS".equals(current.getJobStatus()) || "FAILED".equals(current.getJobStatus())) {
                emitter.complete();
                return emitter;
            }
        } catch (Exception e) {
            emitter.completeWithError(e);
            return emitter;
        }

        CopyOnWriteArrayList<SseEmitter> list = sseEmitters.computeIfAbsent(exportRecordId, k -> new CopyOnWriteArrayList<>());
        list.add(emitter);
        Runnable cleanup = () -> {
            CopyOnWriteArrayList<SseEmitter> currentList = sseEmitters.get(exportRecordId);
            if (currentList != null) {
                currentList.remove(emitter);
                if (currentList.isEmpty()) {
                    sseEmitters.remove(exportRecordId);
                }
            }
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());
        return emitter;
    }

    @Override
    public List<MaskPresetVO> listMaskPresets() {
        return maskPresetCatalog.listPresets();
    }

    private void runAsyncExportJob(Long exportRecordId,
                                   LockedTaskContext ctx,
                                   List<PipelineStep> steps,
                                   String fileFormat,
                                   boolean hasSensitivePlain,
                                   Long operatorId,
                                   String clientIp) {
        long startNs = System.nanoTime();
        String queryId = "EXP-" + exportRecordId + "-" + UUID.randomUUID().toString().substring(0, 6);
        try {
            updateJobProgress(exportRecordId, "RUNNING", 10, "正在校验只读 SQL 并连接源库...");
            ReadOnlySqlGuard.ValidationResult validated = readOnlySqlGuard.validateAndClean(
                    ctx.task().getLockedSqlText(), ctx.dbType());

            String ext = "CSV".equalsIgnoreCase(fileFormat) ? ".csv" : ".xlsx";
            String relPath = LocalDate.now().format(YM_FMT) + "/export_" + exportRecordId + "_"
                    + UUID.randomUUID().toString().replace("-", "").substring(0, 8) + ext;
            Path fullOutputPath = exportsBaseDir.resolve(relPath).normalize();

            DuckDbPipelineExecutor.FullExportExecutionResult res;
            try (Connection srcConn = poolManager.getConnection(ctx.datasource().getId());
                 Statement st = srcConn.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {
                int timeout = ctx.datasource().getQueryTimeoutSec() != null && ctx.datasource().getQueryTimeoutSec() > 0
                        ? Math.max(ctx.datasource().getQueryTimeoutSec(), 300) : 300;
                st.setQueryTimeout(timeout);
                st.setMaxRows(MAX_EXPORT_ROWS + 1);
                try {
                    st.setFetchSize(1000);
                } catch (Exception ignored) {
                }
                try (ResultSet rs = st.executeQuery(validated.getExecutableSql())) {
                    res = duckDbExecutor.executeFullExport(
                            exportRecordId, rs, steps, MAX_EXPORT_ROWS,
                            ctx.request().getId(), fileFormat, fullOutputPath,
                            (pct, msg) -> updateJobProgress(exportRecordId, "RUNNING", pct, msg));
                }
            }

            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;

            // 落盘前 100 行脱敏预览快照（物理文件过期后仍可供归档预览）
            ArchivePreviewSnapshot snapshot = snapshotMapper.selectOne(new LambdaQueryWrapper<ArchivePreviewSnapshot>()
                    .eq(ArchivePreviewSnapshot::getExportRecordId, exportRecordId));
            if (snapshot == null) {
                snapshot = new ArchivePreviewSnapshot();
                snapshot.setExportRecordId(exportRecordId);
            }
            snapshot.setColumnsJson(toJson(res.columns()));
            snapshot.setRowsJson(toJson(res.snapshotRows()));
            snapshot.setRowCount(res.snapshotRows().size());
            snapshot.setIsSensitivePlain(hasSensitivePlain ? 1 : 0);
            if (snapshot.getId() == null) {
                snapshotMapper.insert(snapshot);
            } else {
                snapshotMapper.updateById(snapshot);
            }

            DataExportRecord rec = dataExportRecordMapper.selectById(exportRecordId);
            rec.setRawRowCount(res.rawRowCount());
            rec.setFinalRowCount(res.finalRowCount());
            rec.setFilePath(relPath);
            rec.setFileSize(res.fileSize());
            rec.setFileSha256(res.sha256());
            rec.setExpireTime(LocalDateTime.now().plusDays(defaultExpireDays));
            rec.setJobStatus("SUCCESS");
            rec.setProgressPct(100);
            rec.setStageMsg("导出成功，共输出 " + res.finalRowCount() + " 行");
            rec.setDurationMs(durationMs);
            dataExportRecordMapper.updateById(rec);

            recordExportSqlLog(queryId, operatorId, ctx, "SUCCESS", res.rawRowCount(), durationMs, null, clientIp);

            pushSse(exportRecordId, toJobVO(rec), true);
        } catch (Exception e) {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            if (errMsg.length() > 950) {
                errMsg = errMsg.substring(0, 950);
            }
            log.error("异步 DuckDB 导出任务失败 exportRecordId={}: {}", exportRecordId, errMsg, e);

            DataExportRecord rec = dataExportRecordMapper.selectById(exportRecordId);
            if (rec != null) {
                rec.setJobStatus("FAILED");
                rec.setStageMsg("导出失败");
                rec.setErrorMsg(errMsg);
                rec.setDurationMs(durationMs);
                dataExportRecordMapper.updateById(rec);
                pushSse(exportRecordId, toJobVO(rec), true);
            }
            recordExportSqlLog(queryId, operatorId, ctx, "FAILED", 0, durationMs, errMsg, clientIp);
        }
    }

    private void recordExportSqlLog(String queryId, Long operatorId, LockedTaskContext ctx,
                                    String status, int rowCount, long durationMs, String errMsg, String clientIp) {
        SqlExecLog execLog = new SqlExecLog();
        execLog.setQueryId(queryId);
        execLog.setUserId(operatorId);
        execLog.setExecMode("TASK_EXPORT");
        execLog.setRequestId(ctx.request().getId());
        execLog.setTaskId(ctx.task().getId());
        execLog.setDatasourceId(ctx.datasource().getId());
        execLog.setSqlText(ctx.task().getLockedSqlText());
        execLog.setStatus(status);
        execLog.setRowCount(rowCount);
        execLog.setDurationMs(durationMs);
        execLog.setErrorMsg(errMsg);
        execLog.setClientIp(clientIp);
        sqlExecLogService.recordIndependent(execLog);
    }

    private void updateJobProgress(Long exportRecordId, String status, int pct, String msg) {
        DataExportRecord rec = dataExportRecordMapper.selectById(exportRecordId);
        if (rec == null) {
            return;
        }
        rec.setJobStatus(status);
        rec.setProgressPct(pct);
        rec.setStageMsg(msg);
        dataExportRecordMapper.updateById(rec);
        pushSse(exportRecordId, toJobVO(rec), false);
    }

    private void pushSse(Long exportRecordId, ExportJobVO payload, boolean complete) {
        CopyOnWriteArrayList<SseEmitter> list = sseEmitters.get(exportRecordId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("progress").data(payload));
                if (complete) {
                    emitter.complete();
                }
            } catch (Exception e) {
                list.remove(emitter);
            }
        }
        if (complete) {
            sseEmitters.remove(exportRecordId);
        }
    }

    private DuckDbPipelineExecutor.PreviewExecutionResult runPreviewOnDuckDb(LockedTaskContext ctx,
                                                                              List<PipelineStep> steps,
                                                                              int maxRows) {
        ReadOnlySqlGuard.ValidationResult validated = readOnlySqlGuard.validateAndClean(
                ctx.task().getLockedSqlText(), ctx.dbType());
        try (Connection srcConn = poolManager.getConnection(ctx.datasource().getId());
             Statement st = srcConn.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {
            int timeout = ctx.datasource().getQueryTimeoutSec() != null && ctx.datasource().getQueryTimeoutSec() > 0
                    ? ctx.datasource().getQueryTimeoutSec() : 60;
            st.setQueryTimeout(timeout);
            st.setMaxRows(maxRows + 1);
            try (ResultSet rs = st.executeQuery(validated.getExecutableSql())) {
                return duckDbExecutor.executePreview(rs, steps, maxRows, ctx.request().getId());
            }
        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "DuckDB 二次加工预览失败：" + e.getMessage());
        }
    }

    private LockedTaskContext requireLockedExportTask(Long taskId) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null || !FlowNode.TYPE_EXPORT.equalsIgnoreCase(task.getNodeType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出任务不存在");
        }
        if (!"PENDING".equals(task.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该导出任务当前不可加工，状态：" + task.getStatus());
        }
        if (!loginUser.isSuperAdmin() && !Objects.equals(task.getAssigneeId(), loginUser.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "请先认领该导出任务后再进入二次加工");
        }
        if (task.getLockedDsId() == null || !StringUtils.hasText(task.getLockedSqlText())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请先在 SQL 工作台锁定验证通过的查询语句");
        }
        WfInstance inst = wfInstanceMapper.selectById(task.getInstanceId());
        if (inst == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "关联审批流实例不存在");
        }
        DataRequest req = dataRequestMapper.selectById(inst.getRequestId());
        if (req == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "关联提数申请工单不存在");
        }
        DsDatasource ds = dsDatasourceMapper.selectById(task.getLockedDsId());
        if (ds == null || !Integer.valueOf(1).equals(ds.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "锁定的数据源不存在或已停用");
        }
        DsJdbcDriver drv = dsJdbcDriverMapper.selectById(ds.getDriverId());
        String dbType = drv != null && StringUtils.hasText(drv.getDbType()) ? drv.getDbType() : "MYSQL";
        return new LockedTaskContext(task, req, ds, dbType);
    }

    private ExportJobVO toJobVO(DataExportRecord rec) {
        ExportJobVO vo = new ExportJobVO();
        vo.setExportRecordId(rec.getId());
        vo.setRequestId(rec.getRequestId());
        vo.setTaskId(rec.getTaskId());
        vo.setNodeId(rec.getNodeId());
        vo.setFileFormat(rec.getFileFormat());
        vo.setJobStatus(rec.getJobStatus());
        vo.setProgressPct(rec.getProgressPct());
        vo.setStageMsg(rec.getStageMsg());
        vo.setErrorMsg(rec.getErrorMsg());
        vo.setRawRowCount(rec.getRawRowCount());
        vo.setFinalRowCount(rec.getFinalRowCount());
        vo.setFileSize(rec.getFileSize());
        vo.setFileSha256(rec.getFileSha256());
        vo.setReleaseStatus(rec.getReleaseStatus());
        vo.setExemptReason(rec.getExemptReason());
        vo.setDurationMs(rec.getDurationMs());
        vo.setCreateTime(rec.getCreateTime());
        if (StringUtils.hasText(rec.getSensitiveWarningsJson())) {
            try {
                vo.setSensitiveWarnings(objectMapper.readValue(rec.getSensitiveWarningsJson(),
                        new TypeReference<List<SensitiveWarningVO>>() {}));
            } catch (Exception ignored) {
            }
        }
        return vo;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private record LockedTaskContext(WfTask task, DataRequest request, DsDatasource datasource, String dbType) {
    }
}
