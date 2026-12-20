package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.SysLoginLog;

/**
 * 登录审计日志服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysLoginLogService extends IService<SysLoginLog> {

    /**
     * 独立事务记录登录日志（失败尝试也必须落盘，不随异常回滚）
     *
     * @param userId    用户ID，可为空
     * @param username  尝试账号
     * @param status    结果：0-失败 1-成功
     * @param message   提示信息
     * @param clientIp  客户端IP
     * @param userAgent 客户端UA
     */
    void recordLoginLog(Long userId,
                        String username,
                        Integer status,
                        String message,
                        String clientIp,
                        String userAgent);
}
