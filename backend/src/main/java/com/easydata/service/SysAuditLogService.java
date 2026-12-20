package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.SysAuditLog;

/**
 * 平台操作审计日志服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysAuditLogService extends IService<SysAuditLog> {

    /**
     * 独立事务记录平台审计日志（不随主业务异常回滚而丢失）
     *
     * @param module     模块编码
     * @param action     动作编码
     * @param targetType 目标类型
     * @param targetId   目标ID
     * @param detailObj  变更摘要对象（自动序列化为 JSON）
     * @param result     结果：SUCCESS/FAIL/DENIED
     * @param errorMsg   错误信息
     */
    void record(String module,
                String action,
                String targetType,
                String targetId,
                Object detailObj,
                String result,
                String errorMsg);
}
