package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.DataDownloadLog;

/**
 * 下载审计日志独立落盘服务接口（REQUIRES_NEW 保证拒绝记录不被业务异常回滚）
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DataDownloadLogService extends IService<DataDownloadLog> {

    void recordIndependent(Long exportRecordId, Long downloaderId, String clientIp,
                           String fileSha256, String result, String denyReason);
}
