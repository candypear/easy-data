package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.AuditExportDTO;
import com.easydata.entity.SysAuditLog;
import com.easydata.entity.SysLoginLog;
import com.easydata.vo.DataDownloadLogVO;
import com.easydata.vo.SqlExecLogVO;

import java.io.OutputStream;

/**
 * 全维度安全审计日志查询与导出服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface AuditLogQueryService {

    IPage<SysAuditLog> pageOperationLogs(Page<SysAuditLog> page, String module, String action,
                                         Long operatorId, String traceId, String result,
                                         String keyword, String startTime, String endTime);

    IPage<SysLoginLog> pageLoginLogs(Page<SysLoginLog> page, String username, Integer status,
                                     String clientIp, String startTime, String endTime);

    IPage<SqlExecLogVO> pageSqlLogs(Page<SqlExecLogVO> page, String execMode, String status,
                                    Long datasourceId, Long userId, String keyword,
                                    String startTime, String endTime);

    IPage<DataDownloadLogVO> pageDownloadLogs(Page<DataDownloadLogVO> page, Long exportRecordId,
                                              Long downloaderId, String result,
                                              String startTime, String endTime);

    void exportAuditExcel(AuditExportDTO dto, OutputStream outputStream);
}
