package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DataRequest;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据查询申请工单 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DataRequestMapper extends BaseMapper<DataRequest> {
}
