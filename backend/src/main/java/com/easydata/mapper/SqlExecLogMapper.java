package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SqlExecLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * SQL 执行与只读拦截审计日志 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SqlExecLogMapper extends BaseMapper<SqlExecLog> {
}
