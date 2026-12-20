package com.easydata.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.entity.SysLoginLog;
import com.easydata.mapper.SysLoginLogMapper;
import com.easydata.service.SysLoginLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录审计日志服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysLoginLogServiceImpl extends ServiceImpl<SysLoginLogMapper, SysLoginLog> implements SysLoginLogService {

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordLoginLog(Long userId,
                               String username,
                               Integer status,
                               String message,
                               String clientIp,
                               String userAgent) {
        SysLoginLog logEntity = new SysLoginLog();
        logEntity.setUserId(userId);
        logEntity.setUsername(username == null ? "" : username);
        logEntity.setStatus(status);
        logEntity.setMessage(message);
        logEntity.setClientIp(clientIp);
        logEntity.setUserAgent(userAgent);
        save(logEntity);
    }
}
