package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.DataDownloadLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 导出文件下载审计日志 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface DataDownloadLogMapper extends BaseMapper<DataDownloadLog> {
}
