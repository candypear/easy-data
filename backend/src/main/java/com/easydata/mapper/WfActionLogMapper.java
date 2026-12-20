package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.WfActionLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批流操作审计轨迹 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface WfActionLogMapper extends BaseMapper<WfActionLog> {
}
