package com.easydata.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.entity.DataDownloadLog;
import com.easydata.mapper.DataDownloadLogMapper;
import com.easydata.service.DataDownloadLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 下载审计日志独立事务落盘实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DataDownloadLogServiceImpl extends ServiceImpl<DataDownloadLogMapper, DataDownloadLog>
        implements DataDownloadLogService {

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordIndependent(Long exportRecordId, Long downloaderId, String clientIp,
                                  String fileSha256, String result, String denyReason) {
        DataDownloadLog log = new DataDownloadLog();
        log.setExportRecordId(exportRecordId);
        log.setDownloaderId(downloaderId != null ? downloaderId : 0L);
        log.setDownloadTime(LocalDateTime.now());
        log.setClientIp(clientIp);
        log.setFileSha256(fileSha256);
        log.setResult(result);
        log.setDenyReason(denyReason);
        this.save(log);
    }
}
