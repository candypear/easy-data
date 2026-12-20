package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.ResultCode;
import com.easydata.dto.AuditExportDTO;
import com.easydata.entity.DataDownloadLog;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.SqlExecLog;
import com.easydata.entity.SysAuditLog;
import com.easydata.entity.SysLoginLog;
import com.easydata.entity.SysUser;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataDownloadLogMapper;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.SqlExecLogMapper;
import com.easydata.mapper.SysAuditLogMapper;
import com.easydata.mapper.SysLoginLogMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.service.AuditLogQueryService;
import com.easydata.vo.DataDownloadLogVO;
import com.easydata.vo.SqlExecLogVO;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 全维度审计日志查询（操作 / 登录 / SQL / 下载）与 SXSSFWorkbook Excel 流式导出服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class AuditLogQueryServiceImpl implements AuditLogQueryService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysAuditLogMapper sysAuditLogMapper;
    private final SysLoginLogMapper sysLoginLogMapper;
    private final SqlExecLogMapper sqlExecLogMapper;
    private final DataDownloadLogMapper downloadLogMapper;
    private final DataExportRecordMapper exportRecordMapper;
    private final DataRequestMapper dataRequestMapper;
    private final DsDatasourceMapper dsDatasourceMapper;
    private final SysUserMapper sysUserMapper;

    public AuditLogQueryServiceImpl(SysAuditLogMapper sysAuditLogMapper,
                                    SysLoginLogMapper sysLoginLogMapper,
                                    SqlExecLogMapper sqlExecLogMapper,
                                    DataDownloadLogMapper downloadLogMapper,
                                    DataExportRecordMapper exportRecordMapper,
                                    DataRequestMapper dataRequestMapper,
                                    DsDatasourceMapper dsDatasourceMapper,
                                    SysUserMapper sysUserMapper) {
        this.sysAuditLogMapper = sysAuditLogMapper;
        this.sysLoginLogMapper = sysLoginLogMapper;
        this.sqlExecLogMapper = sqlExecLogMapper;
        this.downloadLogMapper = downloadLogMapper;
        this.exportRecordMapper = exportRecordMapper;
        this.dataRequestMapper = dataRequestMapper;
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public IPage<SysAuditLog> pageOperationLogs(Page<SysAuditLog> page, String module, String action,
                                                Long operatorId, String traceId, String result,
                                                String keyword, String startTime, String endTime) {
        LambdaQueryWrapper<SysAuditLog> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(module)) {
            w.eq(SysAuditLog::getModule, module.trim());
        }
        if (StringUtils.hasText(action)) {
            w.eq(SysAuditLog::getAction, action.trim());
        }
        if (operatorId != null) {
            w.eq(SysAuditLog::getOperatorId, operatorId);
        }
        if (StringUtils.hasText(traceId)) {
            w.eq(SysAuditLog::getTraceId, traceId.trim());
        }
        if (StringUtils.hasText(result)) {
            w.eq(SysAuditLog::getResult, result.trim().toUpperCase());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            w.and(q -> q.like(SysAuditLog::getOperatorName, kw)
                    .or().like(SysAuditLog::getDetailJson, kw)
                    .or().like(SysAuditLog::getAction, kw)
                    .or().like(SysAuditLog::getTargetId, kw));
        }
        LocalDateTime start = parseDateTime(startTime, true);
        LocalDateTime end = parseDateTime(endTime, false);
        if (start != null) {
            w.ge(SysAuditLog::getCreateTime, start);
        }
        if (end != null) {
            w.le(SysAuditLog::getCreateTime, end);
        }
        w.orderByDesc(SysAuditLog::getId);
        return sysAuditLogMapper.selectPage(page, w);
    }

    @Override
    public IPage<SysLoginLog> pageLoginLogs(Page<SysLoginLog> page, String username, Integer status,
                                            String clientIp, String startTime, String endTime) {
        LambdaQueryWrapper<SysLoginLog> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            w.like(SysLoginLog::getUsername, username.trim());
        }
        if (status != null) {
            w.eq(SysLoginLog::getStatus, status);
        }
        if (StringUtils.hasText(clientIp)) {
            w.like(SysLoginLog::getClientIp, clientIp.trim());
        }
        LocalDateTime start = parseDateTime(startTime, true);
        LocalDateTime end = parseDateTime(endTime, false);
        if (start != null) {
            w.ge(SysLoginLog::getCreateTime, start);
        }
        if (end != null) {
            w.le(SysLoginLog::getCreateTime, end);
        }
        w.orderByDesc(SysLoginLog::getId);
        return sysLoginLogMapper.selectPage(page, w);
    }

    @Override
    public IPage<SqlExecLogVO> pageSqlLogs(Page<SqlExecLogVO> page, String execMode, String status,
                                           Long datasourceId, Long userId, String keyword,
                                           String startTime, String endTime) {
        LambdaQueryWrapper<SqlExecLog> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(execMode)) {
            w.eq(SqlExecLog::getExecMode, execMode.trim().toUpperCase());
        }
        if (StringUtils.hasText(status)) {
            w.eq(SqlExecLog::getStatus, status.trim().toUpperCase());
        }
        if (datasourceId != null) {
            w.eq(SqlExecLog::getDatasourceId, datasourceId);
        }
        if (userId != null) {
            w.eq(SqlExecLog::getUserId, userId);
        }
        if (StringUtils.hasText(keyword)) {
            w.like(SqlExecLog::getSqlText, keyword.trim());
        }
        LocalDateTime start = parseDateTime(startTime, true);
        LocalDateTime end = parseDateTime(endTime, false);
        if (start != null) {
            w.ge(SqlExecLog::getCreateTime, start);
        }
        if (end != null) {
            w.le(SqlExecLog::getCreateTime, end);
        }
        w.orderByDesc(SqlExecLog::getId);

        Page<SqlExecLog> raw = sqlExecLogMapper.selectPage(new Page<>(page.getCurrent(), page.getSize()), w);
        List<SqlExecLog> list = raw.getRecords();

        Set<Long> uids = list.stream().map(SqlExecLog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> dsIds = list.stream().map(SqlExecLog::getDatasourceId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(uids);
        Map<Long, String> dsNames = dsIds.isEmpty() ? Collections.emptyMap() :
                dsDatasourceMapper.selectBatchIds(dsIds).stream().collect(Collectors.toMap(DsDatasource::getId, DsDatasource::getName, (a, b) -> a));

        List<SqlExecLogVO> vos = new ArrayList<>(list.size());
        for (SqlExecLog r : list) {
            SqlExecLogVO vo = new SqlExecLogVO();
            vo.setId(r.getId());
            vo.setQueryId(r.getQueryId());
            vo.setUserId(r.getUserId());
            vo.setUserName(userNames.getOrDefault(r.getUserId(), "用户#" + r.getUserId()));
            vo.setExecMode(r.getExecMode());
            vo.setRequestId(r.getRequestId());
            vo.setTaskId(r.getTaskId());
            vo.setDatasourceId(r.getDatasourceId());
            vo.setDatasourceName(dsNames.get(r.getDatasourceId()));
            vo.setSqlText(r.getSqlText());
            vo.setStatus(r.getStatus());
            vo.setRowCount(r.getRowCount());
            vo.setDurationMs(r.getDurationMs());
            vo.setErrorMsg(r.getErrorMsg());
            vo.setClientIp(r.getClientIp());
            vo.setCreateTime(r.getCreateTime());
            vos.add(vo);
        }
        Page<SqlExecLogVO> out = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        out.setRecords(vos);
        return out;
    }

    @Override
    public IPage<DataDownloadLogVO> pageDownloadLogs(Page<DataDownloadLogVO> page, Long exportRecordId,
                                                     Long downloaderId, String result,
                                                     String startTime, String endTime) {
        LambdaQueryWrapper<DataDownloadLog> w = new LambdaQueryWrapper<>();
        if (exportRecordId != null) {
            w.eq(DataDownloadLog::getExportRecordId, exportRecordId);
        }
        if (downloaderId != null) {
            w.eq(DataDownloadLog::getDownloaderId, downloaderId);
        }
        if (StringUtils.hasText(result)) {
            w.eq(DataDownloadLog::getResult, result.trim().toUpperCase());
        }
        LocalDateTime start = parseDateTime(startTime, true);
        LocalDateTime end = parseDateTime(endTime, false);
        if (start != null) {
            w.ge(DataDownloadLog::getDownloadTime, start);
        }
        if (end != null) {
            w.le(DataDownloadLog::getDownloadTime, end);
        }
        w.orderByDesc(DataDownloadLog::getId);

        Page<DataDownloadLog> raw = downloadLogMapper.selectPage(new Page<>(page.getCurrent(), page.getSize()), w);
        List<DataDownloadLog> list = raw.getRecords();

        Set<Long> uids = list.stream().map(DataDownloadLog::getDownloaderId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> expIds = list.stream().map(DataDownloadLog::getExportRecordId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(uids);
        Map<Long, DataExportRecord> expMap = expIds.isEmpty() ? Collections.emptyMap() :
                exportRecordMapper.selectBatchIds(expIds).stream().collect(Collectors.toMap(DataExportRecord::getId, x -> x));
        Set<Long> reqIds = expMap.values().stream().map(DataExportRecord::getRequestId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, DataRequest> reqMap = reqIds.isEmpty() ? Collections.emptyMap() :
                dataRequestMapper.selectBatchIds(reqIds).stream().collect(Collectors.toMap(DataRequest::getId, x -> x));

        List<DataDownloadLogVO> vos = new ArrayList<>(list.size());
        for (DataDownloadLog r : list) {
            DataDownloadLogVO vo = new DataDownloadLogVO();
            vo.setId(r.getId());
            vo.setExportRecordId(r.getExportRecordId());
            vo.setDownloaderId(r.getDownloaderId());
            vo.setDownloaderName(userNames.getOrDefault(r.getDownloaderId(), "用户#" + r.getDownloaderId()));
            vo.setDownloadTime(r.getDownloadTime());
            vo.setClientIp(r.getClientIp());
            vo.setFileSha256(r.getFileSha256());
            vo.setResult(r.getResult());
            vo.setDenyReason(r.getDenyReason());
            DataExportRecord exp = expMap.get(r.getExportRecordId());
            if (exp != null) {
                DataRequest req = reqMap.get(exp.getRequestId());
                if (req != null) {
                    vo.setRequestNo(req.getRequestNo());
                    vo.setRequestTitle(req.getTitle());
                }
            }
            vos.add(vo);
        }
        Page<DataDownloadLogVO> out = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        out.setRecords(vos);
        return out;
    }

    @Override
    public void exportAuditExcel(AuditExportDTO dto, OutputStream outputStream) {
        String tab = dto != null && StringUtils.hasText(dto.getTab()) ? dto.getTab().trim().toLowerCase() : "operation";
        try (SXSSFWorkbook wb = new SXSSFWorkbook(100)) {
            Sheet sheet = wb.createSheet("审计日志_" + tab);
            switch (tab) {
                case "login" -> {
                    writeHeader(sheet, "ID", "用户名", "客户端IP", "状态", "说明", "UA", "时间");
                    List<SysLoginLog> rows = pageLoginLogs(new Page<>(1, 5000), dto.getKeyword(), null,
                            null, dto.getStartTime(), dto.getEndTime()).getRecords();
                    for (int i = 0; i < rows.size(); i++) {
                        SysLoginLog r = rows.get(i);
                        writeRow(sheet, i + 1, r.getId(), r.getUsername(), r.getClientIp(),
                                Integer.valueOf(1).equals(r.getStatus()) ? "成功" : "失败",
                                r.getMessage(), r.getUserAgent(), fmt(r.getCreateTime()));
                    }
                }
                case "sql" -> {
                    writeHeader(sheet, "ID", "执行人", "模式", "数据源", "状态", "行数", "耗时(ms)", "SQL语句", "错误信息", "IP", "时间");
                    List<SqlExecLogVO> rows = pageSqlLogs(new Page<>(1, 5000), null, dto.getResult(),
                            null, null, dto.getKeyword(), dto.getStartTime(), dto.getEndTime()).getRecords();
                    for (int i = 0; i < rows.size(); i++) {
                        SqlExecLogVO r = rows.get(i);
                        writeRow(sheet, i + 1, r.getId(), r.getUserName(), r.getExecMode(), r.getDatasourceName(),
                                r.getStatus(), r.getRowCount(), r.getDurationMs(), r.getSqlText(), r.getErrorMsg(),
                                r.getClientIp(), fmt(r.getCreateTime()));
                    }
                }
                case "download" -> {
                    writeHeader(sheet, "ID", "归档记录ID", "工单号", "工单标题", "下载人", "结果", "拒绝原因", "文件SHA256", "IP", "时间");
                    List<DataDownloadLogVO> rows = pageDownloadLogs(new Page<>(1, 5000), null, null,
                            dto.getResult(), dto.getStartTime(), dto.getEndTime()).getRecords();
                    for (int i = 0; i < rows.size(); i++) {
                        DataDownloadLogVO r = rows.get(i);
                        writeRow(sheet, i + 1, r.getId(), r.getExportRecordId(), r.getRequestNo(), r.getRequestTitle(),
                                r.getDownloaderName(), r.getResult(), r.getDenyReason(), r.getFileSha256(),
                                r.getClientIp(), fmt(r.getDownloadTime()));
                    }
                }
                default -> {
                    writeHeader(sheet, "ID", "模块", "动作", "操作人", "目标类型", "目标ID", "结果", "摘要", "TraceId", "IP", "时间");
                    List<SysAuditLog> rows = pageOperationLogs(new Page<>(1, 5000), dto != null ? dto.getModule() : null,
                            dto != null ? dto.getAction() : null, null, null, dto != null ? dto.getResult() : null,
                            dto != null ? dto.getKeyword() : null, dto != null ? dto.getStartTime() : null,
                            dto != null ? dto.getEndTime() : null).getRecords();
                    for (int i = 0; i < rows.size(); i++) {
                        SysAuditLog r = rows.get(i);
                        writeRow(sheet, i + 1, r.getId(), r.getModule(), r.getAction(), r.getOperatorName(),
                                r.getTargetType(), r.getTargetId(), r.getResult(), r.getDetailJson(),
                                r.getTraceId(), r.getClientIp(), fmt(r.getCreateTime()));
                    }
                }
            }
            wb.write(outputStream);
            wb.dispose();
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "导出审计日志失败：" + e.getMessage());
        }
    }

    private void writeHeader(Sheet sheet, String... headers) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            row.createCell(i).setCellValue(headers[i]);
        }
    }

    private void writeRow(Sheet sheet, int rowIdx, Object... vals) {
        Row row = sheet.createRow(rowIdx);
        for (int i = 0; i < vals.length; i++) {
            row.createCell(i).setCellValue(vals[i] == null ? "" : String.valueOf(vals[i]));
        }
    }

    private String fmt(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DT_FMT);
    }

    private LocalDateTime parseDateTime(String text, boolean isStart) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String s = text.trim();
        try {
            if (s.length() == 10) {
                LocalDate d = LocalDate.parse(s);
                return isStart ? d.atStartOfDay() : d.atTime(23, 59, 59);
            }
            return LocalDateTime.parse(s.replace("T", " "), DT_FMT);
        } catch (Exception e) {
            return null;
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
}
