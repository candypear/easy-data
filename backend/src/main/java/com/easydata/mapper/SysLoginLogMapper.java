package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录审计日志 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {
}
