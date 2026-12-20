package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DsJdbcDriver;
import org.apache.ibatis.annotations.Mapper;

/**
 * 自定义 JDBC 驱动 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DsJdbcDriverMapper extends BaseMapper<DsJdbcDriver> {
}
