package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 平台全局操作审计日志 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysAuditLogMapper extends BaseMapper<SysAuditLog> {
}
