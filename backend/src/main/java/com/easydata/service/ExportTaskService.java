package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.vo.WfTaskVO;

/**
 * 导出任务池服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface ExportTaskService {

    IPage<WfTaskVO> pageExportTasks(Page<WfTaskVO> page, String tab, String keyword);

    void claim(Long taskId);

    void release(Long taskId, DataRequestActionDTO dto);

    void transfer(Long taskId, WfTaskTransferDTO dto);

    void complete(Long taskId, DataRequestActionDTO dto);

    void returnTask(Long taskId, WfTaskReturnDTO dto);
}
