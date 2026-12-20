package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.DataRequestSaveDTO;
import com.easydata.dto.DataRequestSubmitDTO;
import com.easydata.dto.ValidationGroups;
import com.easydata.entity.DataRequest;
import com.easydata.service.DataRequestService;
import com.easydata.vo.DataRequestVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据查询申请工单接口（含 5 档行级数据权限隔离与全生命周期操作）
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/data-requests")
public class DataRequestController {

    private final DataRequestService dataRequestService;

    public DataRequestController(DataRequestService dataRequestService) {
        this.dataRequestService = dataRequestService;
    }

    /**
     * 分页查询工单列表（受 5 档行级数据权限隔离）
     */
    @GetMapping
    @PreAuthorize("@perm.has('request:apply:list')")
    public Result<IPage<DataRequestVO>> page(
            Page<DataRequest> page,
            @RequestParam(value = "statusTab", required = false) String statusTab,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "purposeType", required = false) String purposeType) {
        return Result.success(dataRequestService.pageRequests(page, statusTab, status, keyword, deptId, purposeType));
    }

    /**
     * 查询工单详情（含附件、流程时间线与已释放导出文件列表）
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('request:apply:view')")
    public Result<DataRequestVO> detail(@PathVariable Long id) {
        return Result.success(dataRequestService.getRequestDetail(id));
    }

    /**
     * 创建草稿或直接提交审批
     */
    @PostMapping
    @PreAuthorize("@perm.has('request:apply:add')")
    public Result<DataRequestVO> create(@Validated(ValidationGroups.Create.class) @RequestBody DataRequestSaveDTO dto) {
        return Result.success(dataRequestService.createRequest(dto));
    }

    /**
     * 修改草稿 / 被退回 / 被驳回 / 已撤回工单
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('request:apply:edit')")
    public Result<DataRequestVO> update(@PathVariable Long id,
                                        @Validated(ValidationGroups.Update.class) @RequestBody DataRequestSaveDTO dto) {
        return Result.success(dataRequestService.updateRequest(id, dto));
    }

    /**
     * 提交草稿或重提已退回/驳回工单
     */
    @PostMapping("/{id}/submit")
    @PreAuthorize("@perm.has('request:apply:submit')")
    public Result<DataRequestVO> submit(@PathVariable Long id,
                                        @RequestBody(required = false) DataRequestSubmitDTO dto) {
        return Result.success(dataRequestService.submitRequest(id, dto));
    }

    /**
     * 撤回申请（首位处理人处理前允许）
     */
    @PostMapping("/{id}/withdraw")
    @PreAuthorize("@perm.has('request:apply:withdraw')")
    public Result<Void> withdraw(@PathVariable Long id,
                                 @Valid @RequestBody(required = false) DataRequestActionDTO dto) {
        dataRequestService.withdrawRequest(id, dto);
        return Result.success();
    }

    /**
     * 催办当前待办节点（受冷却频率限制）
     */
    @PostMapping("/{id}/urge")
    @PreAuthorize("@perm.has('request:apply:view')")
    public Result<Void> urge(@PathVariable Long id,
                             @Valid @RequestBody(required = false) DataRequestActionDTO dto) {
        dataRequestService.urgeRequest(id, dto);
        return Result.success();
    }

    /**
     * 复制历史工单生成新草稿
     */
    @PostMapping("/{id}/copy")
    @PreAuthorize("@perm.has('request:apply:add')")
    public Result<DataRequestVO> copy(@PathVariable Long id) {
        return Result.success(dataRequestService.copyRequest(id));
    }

    /**
     * 删除草稿工单
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('request:apply:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        dataRequestService.deleteDraftRequest(id);
        return Result.success();
    }
}
