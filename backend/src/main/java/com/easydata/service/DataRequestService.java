package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.DataRequestSaveDTO;
import com.easydata.dto.DataRequestSubmitDTO;
import com.easydata.entity.DataRequest;
import com.easydata.vo.DataRequestVO;

/**
 * 数据查询申请工单服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DataRequestService extends IService<DataRequest> {

    IPage<DataRequestVO> pageRequests(Page<DataRequest> page,
                                      String statusTab,
                                      String status,
                                      String keyword,
                                      Long deptId,
                                      String purposeType);

    DataRequestVO getRequestDetail(Long id);

    DataRequestVO createRequest(DataRequestSaveDTO dto);

    DataRequestVO updateRequest(Long id, DataRequestSaveDTO dto);

    DataRequestVO submitRequest(Long id, DataRequestSubmitDTO dto);

    void withdrawRequest(Long id, DataRequestActionDTO dto);

    void urgeRequest(Long id, DataRequestActionDTO dto);

    DataRequestVO copyRequest(Long id);

    void deleteDraftRequest(Long id);
}
