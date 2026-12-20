package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DsColumnMeta;
import org.apache.ibatis.annotations.Mapper;

/**
 * 元数据字段缓存 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DsColumnMetaMapper extends BaseMapper<DsColumnMeta> {
}
