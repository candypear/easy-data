package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.AuditExportDTO;
import com.easydata.entity.SysAuditLog;
import com.easydata.entity.SysLoginLog;
import com.easydata.service.AuditLogQueryService;
import com.easydata.vo.DataDownloadLogVO;
import com.easydata.vo.SqlExecLogVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 全维度安全审计日志查询与导出接口（全局操作 / 登录 / SQL / 下载）
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogQueryService auditLogQueryService;

    public AuditLogController(AuditLogQueryService auditLogQueryService) {
        this.auditLogQueryService = auditLogQueryService;
    }

    /**
     * 分页查询全局操作审计日志
     */
    @GetMapping
    @PreAuthorize("@perm.has('audit:log:list')")
    public Result<IPage<SysAuditLog>> pageOperationLogs(
            Page<SysAuditLog> page,
            @RequestParam(value = "module", required = false) String module,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "operatorId", required = false) Long operatorId,
            @RequestParam(value = "traceId", required = false) String traceId,
            @RequestParam(value = "result", required = false) String result,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime) {
        return Result.success(auditLogQueryService.pageOperationLogs(
                page, module, action, operatorId, traceId, result, keyword, startTime, endTime));
    }

    /**
     * 分页查询全站登录日志
     */
    @GetMapping("/logins")
    @PreAuthorize("@perm.has('audit:log:list')")
    public Result<IPage<SysLoginLog>> pageLoginLogs(
            Page<SysLoginLog> page,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "clientIp", required = false) String clientIp,
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime) {
        return Result.success(auditLogQueryService.pageLoginLogs(page, username, status, clientIp, startTime, endTime));
    }

    /**
     * 分页查询 SQL 执行与只读拦截日志
     */
    @GetMapping("/sql")
    @PreAuthorize("@perm.has('audit:log:list')")
    public Result<IPage<SqlExecLogVO>> pageSqlLogs(
            Page<SqlExecLogVO> page,
            @RequestParam(value = "execMode", required = false) String execMode,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "datasourceId", required = false) Long datasourceId,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime) {
        return Result.success(auditLogQueryService.pageSqlLogs(
                page, execMode, status, datasourceId, userId, keyword, startTime, endTime));
    }

    /**
     * 分页查询导出文件下载审计日志
     */
    @GetMapping("/downloads")
    @PreAuthorize("@perm.has('audit:log:list')")
    public Result<IPage<DataDownloadLogVO>> pageDownloadLogs(
            Page<DataDownloadLogVO> page,
            @RequestParam(value = "exportRecordId", required = false) Long exportRecordId,
            @RequestParam(value = "downloaderId", required = false) Long downloaderId,
            @RequestParam(value = "result", required = false) String result,
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime) {
        return Result.success(auditLogQueryService.pageDownloadLogs(
                page, exportRecordId, downloaderId, result, startTime, endTime));
    }

    /**
     * 导出审计日志 Excel 流
     */
    @PostMapping("/export")
    @PreAuthorize("@perm.has('audit:log:export')")
    public void export(@RequestBody(required = false) AuditExportDTO dto, HttpServletResponse response) throws IOException {
        String tab = dto != null && dto.getTab() != null ? dto.getTab() : "operation";
        String fileName = URLEncoder.encode("easy-data-audit-" + tab + ".xlsx", StandardCharsets.UTF_8);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
        auditLogQueryService.exportAuditExcel(dto != null ? dto : new AuditExportDTO(), response.getOutputStream());
    }
}
