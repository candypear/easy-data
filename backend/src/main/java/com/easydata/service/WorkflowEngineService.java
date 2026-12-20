package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.WfPreviewNodesDTO;
import com.easydata.dto.WfTaskAddSignDTO;
import com.easydata.dto.WfTaskHandleDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.entity.DataRequest;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfVersion;
import com.easydata.vo.WfCcRecordVO;
import com.easydata.vo.WfPreviewNodeVO;
import com.easydata.vo.WfReturnTargetVO;
import com.easydata.vo.WfTaskVO;
import com.easydata.vo.WfTimelineVO;

import java.util.List;
import java.util.Map;

/**
 * 自研节点树审批流运行时引擎服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface WorkflowEngineService {

    /**
     * 根据显式指定的 definitionId 与当前表单草稿，演算命中路径并标记 INITIATOR_SELECT 候选人
     */
    List<WfPreviewNodeVO> previewNodes(WfPreviewNodesDTO dto);

    /**
     * 提交前强校验命中路径上所有 INITIATOR_SELECT 节点的必填性、单/多选与候选人范围
     */
    void validateInitiatorSelections(WfVersion version, Map<String, Object> formValues,
                                     Map<String, List<Long>> selectedAssignees);

    /**
     * 启动新流程实例（创建 wf_instance、写 SUBMIT 轨迹并推进至首个停留节点）
     */
    WfInstance startInstance(DataRequest request, WfDefinition definition, WfVersion version,
                             Map<String, Object> formSnapshot, Map<String, List<Long>> selectedAssignees);

    /**
     * 退回至 START 或被驳回后修改重提（round_no + 1，沿用原绑定版本或最新已发布版本重新演算路径）
     */
    WfInstance resubmitInstance(WfInstance instance, DataRequest request, WfVersion version,
                                Map<String, Object> formSnapshot, Map<String, List<Long>> selectedAssignees);

    /**
     * 发起人撤回申请（默认首位审批人处理前允许）
     */
    void withdrawInstance(Long requestId, Long operatorId, String comment);

    /**
     * 待我审批分页列表
     */
    IPage<WfTaskVO> pageTodoTasks(Page<WfTaskVO> page, String keyword);

    /**
     * 我已审批分页列表
     */
    IPage<WfTaskVO> pageDoneTasks(Page<WfTaskVO> page, String keyword);

    /**
     * 抄送我的分页列表
     */
    IPage<WfCcRecordVO> pageCcRecords(Page<WfCcRecordVO> page, Integer isRead, String keyword);

    /**
     * 标记抄送记录为已读
     */
    void markCcRead(Long ccId);

    /**
     * 审批同意（支持 OR/AND/SEQ 与加签父子任务联动，乐观锁防重）
     */
    void approveTask(Long taskId, WfTaskHandleDTO dto);

    /**
     * 审批驳回（意见必填，工单置 REJECTED）
     */
    void rejectTask(Long taskId, WfTaskHandleDTO dto);

    /**
     * 查询可退回目标列表（固定含 START + 当前有效路径已通过历史节点）
     */
    List<WfReturnTargetVO> listReturnTargets(Long taskId);

    /**
     * 退回至 START 或任意历史已通过节点（round_no + 1，支持 REPLAY_PATH / RETURN_TO_CURRENT）
     */
    void returnTask(Long taskId, WfTaskReturnDTO dto);

    /**
     * 转交审批任务
     */
    void transferTask(Long taskId, WfTaskTransferDTO dto);

    /**
     * 加签（BEFORE 前加签 / AFTER 后加签）
     */
    void addSignTask(Long taskId, WfTaskAddSignDTO dto);

    /**
     * 查询实例完整多轮次时间线
     */
    WfTimelineVO getTimeline(Long instanceId);

    /**
     * 按工单ID查询时间线（供工单详情与归档详情复用）
     */
    WfTimelineVO getTimelineByRequestId(Long requestId);

    /**
     * 导出任务：乐观锁抢占认领
     */
    void claimExportTask(Long taskId, Long operatorId);

    /**
     * 导出任务：释放回任务池
     */
    void releaseExportTask(Long taskId, Long operatorId, String comment);

    /**
     * 导出任务：转派给其他导出人
     */
    void transferExportTask(Long taskId, Long operatorId, Long targetUserId, String comment);

    /**
     * 导出任务：完成交付并按 releaseTiming（ON_NODE_COMPLETE / ON_FLOW_END）推进流程
     */
    void completeExportTask(Long taskId, Long operatorId, String comment);
}
