package com.easydata.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.entity.SysAuditLog;
import com.easydata.filter.TraceIdFilter;
import com.easydata.mapper.SysAuditLogMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.SysAuditLogService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 平台操作审计日志服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysAuditLogServiceImpl extends ServiceImpl<SysAuditLogMapper, SysAuditLog> implements SysAuditLogService {

    private static final Logger log = LoggerFactory.getLogger(SysAuditLogServiceImpl.class);

    private final ObjectMapper objectMapper;

    public SysAuditLogServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(String module,
                       String action,
                       String targetType,
                       String targetId,
                       Object detailObj,
                       String result,
                       String errorMsg) {
        SysAuditLog entity = new SysAuditLog();
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser != null) {
            entity.setOperatorId(loginUser.getUserId());
            entity.setOperatorName(loginUser.getRealName());
        }
        entity.setModule(module);
        entity.setAction(action);
        entity.setTargetType(targetType);
        entity.setTargetId(targetId);
        entity.setTraceId(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY));
        entity.setClientIp(SecurityUtils.getClientIp());
        entity.setResult(result == null ? "SUCCESS" : result);
        entity.setErrorMsg(truncate(errorMsg, 500));
        if (detailObj != null) {
            if (detailObj instanceof String str) {
                entity.setDetailJson(str);
            } else {
                try {
                    entity.setDetailJson(objectMapper.writeValueAsString(detailObj));
                } catch (JsonProcessingException e) {
                    log.warn("审计日志详情序列化失败: {}", e.getMessage());
                }
            }
        }
        save(entity);
    }

    private String truncate(String str, int maxLen) {
        if (str == null || str.length() <= maxLen) {
            return str;
        }
        return str.substring(0, maxLen);
    }
}
