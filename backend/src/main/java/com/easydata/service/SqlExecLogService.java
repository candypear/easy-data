package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.SqlExecLog;

/**
 * SQL 执行与只读拦截独立审计日志服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SqlExecLogService extends IService<SqlExecLog> {

    /**
     * 独立事务落盘 SQL 执行或拦截日志（不受业务异常回滚影响）
     *
     * @param entity 日志实体
     * @return 落盘后的日志实体（含自增ID）
     */
    SqlExecLog recordIndependent(SqlExecLog entity);
}
