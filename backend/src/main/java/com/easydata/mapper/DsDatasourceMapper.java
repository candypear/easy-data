package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DsDatasource;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源连接配置 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DsDatasourceMapper extends BaseMapper<DsDatasource> {
}
