package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.WfTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批与导出节点任务 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface WfTaskMapper extends BaseMapper<WfTask> {
}
