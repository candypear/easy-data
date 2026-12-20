package com.easydata.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.entity.SqlExecLog;
import com.easydata.mapper.SqlExecLogMapper;
import com.easydata.service.SqlExecLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * SQL 执行与只读拦截独立审计日志服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SqlExecLogServiceImpl extends ServiceImpl<SqlExecLogMapper, SqlExecLog> implements SqlExecLogService {

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public SqlExecLog recordIndependent(SqlExecLog entity) {
        if (entity.getErrorMsg() != null && entity.getErrorMsg().length() > 1000) {
            entity.setErrorMsg(entity.getErrorMsg().substring(0, 1000));
        }
        save(entity);
        return entity;
    }
}
