package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.ResultCode;
import com.easydata.datasource.DatasourcePoolManager;
import com.easydata.dto.SqlCancelDTO;
import com.easydata.dto.SqlDraftSaveDTO;
import com.easydata.dto.SqlExecuteDTO;
import com.easydata.dto.SqlLockPipelineDTO;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.entity.SqlDraft;
import com.easydata.entity.SqlExecLog;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfTask;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.easydata.mapper.SqlDraftMapper;
import com.easydata.mapper.SqlExecLogMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DsDatasourceService;
import com.easydata.service.SqlExecLogService;
import com.easydata.service.SqlWorkbenchService;
import com.easydata.service.SysAuditLogService;
import com.easydata.sqlguard.ReadOnlySqlGuard;
import com.easydata.sqlguard.SqlBlockedException;
import com.easydata.vo.SqlDraftVO;
import com.easydata.vo.SqlExecLogVO;
import com.easydata.vo.SqlExecuteResultVO;
import com.easydata.vo.SqlLockResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.Reader;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SQL 工作台只读查询、取消、历史、草稿与 Pipeline 锁定服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SqlWorkbenchServiceImpl implements SqlWorkbenchService, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(SqlWorkbenchServiceImpl.class);
    private static final int PREVIEW_TEXT_MAX_CHARS = 2000;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DsDatasourceMapper dsDatasourceMapper;
    private final DsJdbcDriverMapper dsJdbcDriverMapper;
    private final SqlDraftMapper sqlDraftMapper;
    private final SqlExecLogMapper sqlExecLogMapper;
    private final WfTaskMapper wfTaskMapper;
    private final SysUserMapper sysUserMapper;
    private final DsDatasourceService dsDatasourceService;
    private final DatasourcePoolManager poolManager;
    private final ReadOnlySqlGuard readOnlySqlGuard;
    private final SqlExecLogService sqlExecLogService;
    private final SysAuditLogService sysAuditLogService;

    @Value("${easydata.sql-workbench.preview-max-rows:1000}")
    private int hardPreviewMaxRows = 1000;

    @Value("${easydata.sql-workbench.default-timeout-seconds:60}")
    private int defaultTimeoutSeconds = 60;

    /** 活跃执行中的 Statement 注册表：queryId -> ActiveQuery */
    private final Map<String, ActiveQuery> activeQueries = new ConcurrentHashMap<>();

    /** 超时 watchdog 守护线程池（针对 Caché 2016.2 等旧驱动 setQueryTimeout 兜底） */
    private final ScheduledExecutorService watchdogExecutor = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "sql-watchdog");
        t.setDaemon(true);
        return t;
    });

    public SqlWorkbenchServiceImpl(DsDatasourceMapper dsDatasourceMapper,
                                   DsJdbcDriverMapper dsJdbcDriverMapper,
                                   SqlDraftMapper sqlDraftMapper,
                                   SqlExecLogMapper sqlExecLogMapper,
                                   WfTaskMapper wfTaskMapper,
                                   SysUserMapper sysUserMapper,
                                   DsDatasourceService dsDatasourceService,
                                   DatasourcePoolManager poolManager,
                                   ReadOnlySqlGuard readOnlySqlGuard,
                                   SqlExecLogService sqlExecLogService,
                                   SysAuditLogService sysAuditLogService) {
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.dsJdbcDriverMapper = dsJdbcDriverMapper;
        this.sqlDraftMapper = sqlDraftMapper;
        this.sqlExecLogMapper = sqlExecLogMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.sysUserMapper = sysUserMapper;
        this.dsDatasourceService = dsDatasourceService;
        this.poolManager = poolManager;
        this.readOnlySqlGuard = readOnlySqlGuard;
        this.sqlExecLogService = sqlExecLogService;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public SqlExecuteResultVO executePreview(SqlExecuteDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String clientIp = SecurityUtils.getClientIp();
        String queryId = StringUtils.hasText(dto.getQueryId())
                ? dto.getQueryId().trim()
                : "q_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        // 1. 校验数据源工作台访问权限
        dsDatasourceService.assertUserCanAccess(loginUser, dto.getDatasourceId(), "workbench");
        DsDatasource ds = dsDatasourceMapper.selectById(dto.getDatasourceId());
        DsJdbcDriver driver = dsJdbcDriverMapper.selectById(ds.getDriverId());
        if (driver == null) {
            throw new BusinessException("数据源关联驱动不存在");
        }

        // 2. 校验执行模式（仅允许 EXPLORE / TASK_PREVIEW；关联任务时校验归属）
        String execMode = "TASK_PREVIEW".equalsIgnoreCase(dto.getExecMode()) ? "TASK_PREVIEW" : "EXPLORE";
        Long taskId = null;
        if ("TASK_PREVIEW".equals(execMode)) {
            if (dto.getTaskId() == null) {
                throw new BusinessException("工单预览模式必须提供 taskId");
            }
            WfTask task = requireOwnedExportTask(dto.getTaskId(), loginUser);
            taskId = task.getId();
        }

        long startMs = System.currentTimeMillis();

        // 3. 四道防线只读安全校验（拦截时独立记录 BLOCKED 日志后抛出异常）
        ReadOnlySqlGuard.ValidationResult guardResult;
        try {
            guardResult = readOnlySqlGuard.validateAndClean(dto.getSqlText(), driver.getDbType());
        } catch (SqlBlockedException blocked) {
            recordExecLog(queryId, loginUser.getUserId(), execMode, null, taskId,
                    ds.getId(), dto.getSqlText(), "BLOCKED", 0, System.currentTimeMillis() - startMs,
                    blocked.getMessage(), clientIp);
            throw blocked;
        }

        // 4. 计算硬上限预览行数与超时时间
        int dsLimit = ds.getMaxPreviewRows() == null ? hardPreviewMaxRows : Math.min(ds.getMaxPreviewRows(), hardPreviewMaxRows);
        int requestedMax = (dto.getMaxRows() != null && dto.getMaxRows() > 0) ? Math.min(dto.getMaxRows(), dsLimit) : dsLimit;
        int effectiveMaxRows = Math.max(1, requestedMax);
        int timeoutSec = (ds.getQueryTimeoutSec() != null && ds.getQueryTimeoutSec() > 0)
                ? ds.getQueryTimeoutSec() : defaultTimeoutSeconds;

        ActiveQuery active = null;
        ScheduledFuture<?> watchdogTask = null;

        try (Connection conn = poolManager.getConnection(ds.getId());
             Statement stmt = conn.createStatement()) {
            // 统一采用 JDBC setMaxRows(N+1) 零改写截断，适配 InterSystems Caché 2016.2 等所有方言
            stmt.setMaxRows(effectiveMaxRows + 1);
            try {
                stmt.setQueryTimeout(timeoutSec);
            } catch (Exception ignored) {
            }

            active = new ActiveQuery(queryId, loginUser.getUserId(), stmt);
            activeQueries.put(queryId, active);

            final ActiveQuery watched = active;
            watchdogTask = watchdogExecutor.schedule(() -> {
                if (watched.timedOut.compareAndSet(false, true)) {
                    try {
                        watched.statement.cancel();
                    } catch (Exception ignored) {
                    }
                }
            }, timeoutSec, TimeUnit.SECONDS);

            // 下发原始清洗后 SQL（保留 Caché -> 和 %ID 等真实语法）
            boolean hasResultSet = stmt.execute(guardResult.getExecutableSql());
            List<SqlExecuteResultVO.SqlColumnDefVO> columns = new ArrayList<>();
            List<Map<String, Object>> rows = new ArrayList<>();
            boolean truncated = false;

            if (hasResultSet) {
                try (ResultSet rs = stmt.getResultSet()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int colCount = meta.getColumnCount();
                    List<String> uniqueKeys = new ArrayList<>(colCount);
                    Map<String, Integer> dupCounter = new HashMap<>();
                    for (int i = 1; i <= colCount; i++) {
                        String rawLabel = meta.getColumnLabel(i);
                        if (!StringUtils.hasText(rawLabel)) {
                            rawLabel = meta.getColumnName(i);
                        }
                        if (!StringUtils.hasText(rawLabel)) {
                            rawLabel = "col_" + i;
                        }
                        int count = dupCounter.merge(rawLabel, 1, Integer::sum);
                        String uniqueKey = count == 1 ? rawLabel : rawLabel + "_" + count;
                        uniqueKeys.add(uniqueKey);
                        columns.add(new SqlExecuteResultVO.SqlColumnDefVO(
                                meta.getColumnName(i), uniqueKey, meta.getColumnTypeName(i), meta.getColumnType(i)));
                    }

                    while (rs.next()) {
                        if (rows.size() >= effectiveMaxRows) {
                            truncated = true;
                            break;
                        }
                        Map<String, Object> row = new LinkedHashMap<>(colCount);
                        for (int i = 1; i <= colCount; i++) {
                            row.put(uniqueKeys.get(i - 1), convertCellValue(rs.getObject(i)));
                        }
                        rows.add(row);
                    }
                }
            }

            long durationMs = System.currentTimeMillis() - startMs;
            SqlExecLog savedLog = recordExecLog(queryId, loginUser.getUserId(), execMode, null, taskId,
                    ds.getId(), dto.getSqlText(), "SUCCESS", rows.size(), durationMs, null, clientIp);

            SqlExecuteResultVO vo = new SqlExecuteResultVO();
            vo.setQueryId(queryId);
            vo.setExecLogId(savedLog.getId());
            vo.setStatus("SUCCESS");
            vo.setColumns(columns);
            vo.setRows(rows);
            vo.setRowCount(rows.size());
            vo.setTruncated(truncated);
            vo.setMaxRows(effectiveMaxRows);
            vo.setDurationMs(durationMs);
            vo.setMessage(truncated
                    ? "查询成功，结果已按预览上限截断展示前 " + effectiveMaxRows + " 行"
                    : "查询成功，共返回 " + rows.size() + " 行");
            return vo;
        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startMs;
            String status = "FAILED";
            String message = "SQL 执行失败：" + e.getMessage();
            if (active != null && active.canceled.get()) {
                status = "CANCELED";
                message = "查询已被用户主动中止";
            } else if (active != null && active.timedOut.get()) {
                status = "TIMEOUT";
                message = "查询超时（超过 " + timeoutSec + " 秒）已被系统强制中止";
            }
            recordExecLog(queryId, loginUser.getUserId(), execMode, null, taskId,
                    ds.getId(), dto.getSqlText(), status, 0, durationMs, message, clientIp);
            throw new BusinessException(message);
        } finally {
            if (watchdogTask != null) {
                watchdogTask.cancel(false);
            }
            activeQueries.remove(queryId);
        }
    }

    @Override
    public boolean cancelQuery(SqlCancelDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        ActiveQuery active = activeQueries.get(dto.getQueryId().trim());
        if (active == null) {
            return false;
        }
        if (!loginUser.isSuperAdmin() && !loginUser.getUserId().equals(active.userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权中止他人的查询任务");
        }
        active.canceled.set(true);
        try {
            active.statement.cancel();
            return true;
        } catch (Exception e) {
            log.warn("取消查询 queryId={} 失败：{}", dto.getQueryId(), e.getMessage());
            return false;
        }
    }

    @Override
    public IPage<SqlExecLogVO> pageHistory(Page<SqlExecLogVO> page, Long taskId, Long datasourceId) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        LambdaQueryWrapper<SqlExecLog> wrapper = new LambdaQueryWrapper<>();
        if (taskId != null) {
            wrapper.eq(SqlExecLog::getTaskId, taskId);
        } else if (!loginUser.isSuperAdmin()) {
            wrapper.eq(SqlExecLog::getUserId, loginUser.getUserId());
        }
        if (datasourceId != null) {
            wrapper.eq(SqlExecLog::getDatasourceId, datasourceId);
        }
        wrapper.orderByDesc(SqlExecLog::getCreateTime).orderByDesc(SqlExecLog::getId);

        Page<SqlExecLog> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<SqlExecLog> result = sqlExecLogMapper.selectPage(entityPage, wrapper);
        Page<SqlExecLogVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleLogVOs(result.getRecords()));
        return voPage;
    }

    @Override
    public List<SqlDraftVO> listDrafts(Long taskId) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<SqlDraft> wrapper = new LambdaQueryWrapper<SqlDraft>()
                .eq(SqlDraft::getUserId, userId);
        if (taskId != null) {
            wrapper.eq(SqlDraft::getTaskId, taskId);
        } else {
            wrapper.isNull(SqlDraft::getTaskId);
        }
        wrapper.orderByAsc(SqlDraft::getSortNo).orderByAsc(SqlDraft::getId);
        List<SqlDraftVO> result = new ArrayList<>();
        for (SqlDraft d : sqlDraftMapper.selectList(wrapper)) {
            result.add(toDraftVO(d));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SqlDraftVO saveDraft(SqlDraftSaveDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (dto.getId() != null) {
            SqlDraft existing = sqlDraftMapper.selectById(dto.getId());
            if (existing == null || !userId.equals(existing.getUserId())) {
                throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "草稿不存在或无权编辑");
            }
            if (StringUtils.hasText(dto.getTitle())) {
                existing.setTitle(dto.getTitle().trim());
            }
            if (dto.getDatasourceId() != null) {
                existing.setDatasourceId(dto.getDatasourceId());
            }
            if (dto.getSqlText() != null) {
                existing.setSqlText(dto.getSqlText());
            }
            if (dto.getSortNo() != null) {
                existing.setSortNo(dto.getSortNo());
            }
            sqlDraftMapper.updateById(existing);
            return toDraftVO(existing);
        }
        SqlDraft created = new SqlDraft();
        created.setUserId(userId);
        created.setTaskId(dto.getTaskId());
        created.setTitle(StringUtils.hasText(dto.getTitle()) ? dto.getTitle().trim() : "未命名查询.sql");
        created.setDatasourceId(dto.getDatasourceId());
        created.setSqlText(dto.getSqlText() == null ? "" : dto.getSqlText());
        created.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        sqlDraftMapper.insert(created);
        return toDraftVO(created);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDraft(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        SqlDraft existing = sqlDraftMapper.selectById(id);
        if (existing == null) {
            return;
        }
        if (!userId.equals(existing.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权删除他人草稿");
        }
        sqlDraftMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SqlLockResultVO lockForPipeline(SqlLockPipelineDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        // 硬合规红线：EXPLORE 自由探查模式严禁锁定触发全量导出
        if ("EXPLORE".equalsIgnoreCase(dto.getExecMode()) || dto.getTaskId() == null) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(),
                    "自由探查模式（EXPLORE）仅允许在线预览，禁止锁定并触发全量导出，请先认领审批通过的导出任务");
        }
        if (dto.getExecLogId() != null) {
            SqlExecLog logRecord = sqlExecLogMapper.selectById(dto.getExecLogId());
            if (logRecord != null && "EXPLORE".equalsIgnoreCase(logRecord.getExecMode())) {
                throw new BusinessException(ResultCode.FORBIDDEN.getCode(),
                        "自由探查执行记录不可直接用于导出锁定，请在工单任务模式下验证 SQL 后再锁定");
            }
        }

        dsDatasourceService.assertUserCanAccess(loginUser, dto.getDatasourceId(), "workbench");
        WfTask task = requireOwnedExportTask(dto.getTaskId(), loginUser);

        DsDatasource ds = dsDatasourceMapper.selectById(dto.getDatasourceId());
        DsJdbcDriver driver = dsJdbcDriverMapper.selectById(ds.getDriverId());
        ReadOnlySqlGuard.ValidationResult guardResult = readOnlySqlGuard.validateAndClean(dto.getSqlText(), driver.getDbType());

        task.setLockedDsId(ds.getId());
        task.setLockedSqlText(guardResult.getExecutableSql());
        task.setLockedExecLogId(dto.getExecLogId());
        wfTaskMapper.updateById(task);

        sysAuditLogService.record("EXPORT", "LOCK_SQL_FOR_PIPELINE", "WF_TASK", String.valueOf(task.getId()),
                Map.of("datasourceId", ds.getId(), "execLogId", dto.getExecLogId() == null ? 0L : dto.getExecLogId()),
                "SUCCESS", null);

        return new SqlLockResultVO(task.getId(), ds.getId(), dto.getExecLogId(), guardResult.getExecutableSql());
    }

    @Override
    public void destroy() {
        watchdogExecutor.shutdownNow();
    }

    private WfTask requireOwnedExportTask(Long taskId, LoginUser loginUser) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "导出任务不存在");
        }
        if (!"EXPORT".equalsIgnoreCase(task.getNodeType())) {
            throw new BusinessException("该任务不是数据导出节点（EXPORT）");
        }
        if (!"PENDING".equalsIgnoreCase(task.getStatus())) {
            throw new BusinessException("当前导出任务非待处理状态，无法操作");
        }
        if (task.getAssigneeId() == null) {
            throw new BusinessException("请先在导出任务池认领该任务后再进入工作台");
        }
        if (!loginUser.isSuperAdmin() && !loginUser.getUserId().equals(task.getAssigneeId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "该导出任务已由他人认领，无权操作");
        }
        return task;
    }

    private SqlExecLog recordExecLog(String queryId,
                                     Long userId,
                                     String execMode,
                                     Long requestId,
                                     Long taskId,
                                     Long datasourceId,
                                     String sqlText,
                                     String status,
                                     int rowCount,
                                     long durationMs,
                                     String errorMsg,
                                     String clientIp) {
        SqlExecLog logEntity = new SqlExecLog();
        logEntity.setQueryId(queryId);
        logEntity.setUserId(userId);
        logEntity.setExecMode(execMode);
        logEntity.setRequestId(requestId);
        logEntity.setTaskId(taskId);
        logEntity.setDatasourceId(datasourceId);
        logEntity.setSqlText(sqlText == null ? "" : sqlText);
        logEntity.setStatus(status);
        logEntity.setRowCount(rowCount);
        logEntity.setDurationMs(durationMs);
        logEntity.setErrorMsg(errorMsg);
        logEntity.setClientIp(clientIp);
        return sqlExecLogService.recordIndependent(logEntity);
    }

    private Object convertCellValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().format(TS_FMT);
        }
        if (value instanceof Date d) {
            return d.toLocalDate().toString();
        }
        if (value instanceof Time t) {
            return t.toLocalTime().toString();
        }
        if (value instanceof Clob clob) {
            try (Reader reader = clob.getCharacterStream()) {
                char[] buf = new char[PREVIEW_TEXT_MAX_CHARS + 1];
                int n = reader.read(buf);
                if (n <= 0) {
                    return "";
                }
                if (n > PREVIEW_TEXT_MAX_CHARS) {
                    return new String(buf, 0, PREVIEW_TEXT_MAX_CHARS) + "...(已截断)";
                }
                return new String(buf, 0, n);
            } catch (Exception e) {
                return "<CLOB 读取失败>";
            }
        }
        if (value instanceof Blob blob) {
            try {
                return "<BINARY " + blob.length() + " bytes>";
            } catch (Exception e) {
                return "<BINARY>";
            }
        }
        if (value instanceof byte[] bytes) {
            return "<BINARY " + bytes.length + " bytes>";
        }
        if (value instanceof String str && str.length() > PREVIEW_TEXT_MAX_CHARS) {
            return str.substring(0, PREVIEW_TEXT_MAX_CHARS) + "...(已截断)";
        }
        return value;
    }

    private List<SqlExecLogVO> assembleLogVOs(List<SqlExecLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        Set<Long> dsIds = new LinkedHashSet<>();
        for (SqlExecLog l : logs) {
            if (l.getUserId() != null) {
                userIds.add(l.getUserId());
            }
            if (l.getDatasourceId() != null) {
                dsIds.add(l.getDatasourceId());
            }
        }
        Map<Long, String> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u.getRealName());
            }
        }
        Map<Long, String> dsMap = new HashMap<>();
        if (!dsIds.isEmpty()) {
            for (DsDatasource d : dsDatasourceMapper.selectBatchIds(dsIds)) {
                dsMap.put(d.getId(), d.getName());
            }
        }
        List<SqlExecLogVO> result = new ArrayList<>();
        for (SqlExecLog l : logs) {
            SqlExecLogVO vo = new SqlExecLogVO();
            vo.setId(l.getId());
            vo.setQueryId(l.getQueryId());
            vo.setUserId(l.getUserId());
            vo.setUserName(userMap.getOrDefault(l.getUserId(), ""));
            vo.setExecMode(l.getExecMode());
            vo.setRequestId(l.getRequestId());
            vo.setTaskId(l.getTaskId());
            vo.setDatasourceId(l.getDatasourceId());
            vo.setDatasourceName(dsMap.getOrDefault(l.getDatasourceId(), ""));
            vo.setSqlText(l.getSqlText());
            vo.setStatus(l.getStatus());
            vo.setRowCount(l.getRowCount());
            vo.setDurationMs(l.getDurationMs());
            vo.setErrorMsg(l.getErrorMsg());
            vo.setClientIp(l.getClientIp());
            vo.setCreateTime(l.getCreateTime());
            result.add(vo);
        }
        return result;
    }

    private SqlDraftVO toDraftVO(SqlDraft d) {
        SqlDraftVO vo = new SqlDraftVO();
        vo.setId(d.getId());
        vo.setTaskId(d.getTaskId());
        vo.setTitle(d.getTitle());
        vo.setDatasourceId(d.getDatasourceId());
        vo.setSqlText(d.getSqlText());
        vo.setSortNo(d.getSortNo());
        vo.setUpdateTime(d.getUpdateTime());
        return vo;
    }

    private static class ActiveQuery {
        private final String queryId;
        private final Long userId;
        private final Statement statement;
        private final AtomicBoolean canceled = new AtomicBoolean(false);
        private final AtomicBoolean timedOut = new AtomicBoolean(false);

        private ActiveQuery(String queryId, Long userId, Statement statement) {
            this.queryId = queryId;
            this.userId = userId;
            this.statement = statement;
        }
    }
}
