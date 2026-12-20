package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DataExportRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 导出交付与归档记录 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DataExportRecordMapper extends BaseMapper<DataExportRecord> {
}
