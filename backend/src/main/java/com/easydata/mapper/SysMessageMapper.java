package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysMessage;
import org.apache.ibatis.annotations.Mapper;

/**
 * 站内消息主表 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysMessageMapper extends BaseMapper<SysMessage> {
}
