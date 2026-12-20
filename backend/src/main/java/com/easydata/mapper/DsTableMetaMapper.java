package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DsTableMeta;
import org.apache.ibatis.annotations.Mapper;

/**
 * 元数据表索引缓存 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DsTableMetaMapper extends BaseMapper<DsTableMeta> {
}
