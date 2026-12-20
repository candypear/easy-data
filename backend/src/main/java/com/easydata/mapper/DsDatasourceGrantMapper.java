package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DsDatasourceGrant;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源访问授权 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DsDatasourceGrantMapper extends BaseMapper<DsDatasourceGrant> {
}
