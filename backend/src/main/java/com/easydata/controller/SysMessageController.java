package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.MessagePublishDTO;
import com.easydata.service.SysMessageService;
import com.easydata.vo.MessageManageVO;
import com.easydata.vo.MyMessagesVO;
import com.easydata.vo.QuickSearchVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内消息通知中心接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/messages")
public class SysMessageController {

    private final SysMessageService sysMessageService;

    public SysMessageController(SysMessageService sysMessageService) {
        this.sysMessageService = sysMessageService;
    }

    /**
     * 管理端分页查询全部站内消息
     *
     * @param page     分页参数（current、size）
     * @param keyword  标题关键词，可为空
     * @param category 分类，可为空
     * @param status   状态，可为空
     * @return 消息分页结果
     */
    @GetMapping
    @PreAuthorize("@perm.has('system:message:list')")
    public Result<IPage<MessageManageVO>> pageMessages(
            Page<MessageManageVO> page,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status) {
        return Result.success(sysMessageService.pageMessages(page, keyword, category, status));
    }

    /**
     * 定向发布站内消息
     *
     * @param dto 发布入参
     * @return 发布后的消息视图
     */
    @PostMapping
    @PreAuthorize("@perm.hasAny('system:message:add', 'system:message:publish')")
    public Result<MessageManageVO> publishMessage(@RequestBody @Validated MessagePublishDTO dto) {
        return Result.success(sysMessageService.publishMessage(dto));
    }

    /**
     * 撤回消息
     *
     * @param id 消息ID
     * @return 更新后的消息视图
     */
    @PostMapping("/{id}/withdraw")
    @PreAuthorize("@perm.hasAny('system:message:edit', 'system:message:withdraw')")
    public Result<MessageManageVO> withdrawMessage(@PathVariable Long id) {
        return Result.success(sysMessageService.withdrawMessage(id));
    }

    /**
     * 重新发布消息
     *
     * @param id 消息ID
     * @return 更新后的消息视图
     */
    @PostMapping("/{id}/republish")
    @PreAuthorize("@perm.hasAny('system:message:edit', 'system:message:publish')")
    public Result<MessageManageVO> republishMessage(@PathVariable Long id) {
        return Result.success(sysMessageService.republishMessage(id));
    }

    /**
     * 删除消息
     *
     * @param id 消息ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('system:message:delete')")
    public Result<Void> removeMessage(@PathVariable Long id) {
        sysMessageService.removeMessage(id);
        return Result.success();
    }

    /**
     * 查询当前登录用户的个人消息列表（顶栏小铃铛与收件箱）
     *
     * @return 我的消息包装视图
     */
    @GetMapping("/mine")
    public Result<MyMessagesVO> listMyMessages() {
        return Result.success(sysMessageService.listMyMessages());
    }

    /**
     * 标记单条消息已读
     *
     * @param id 消息ID
     * @return 操作结果
     */
    @PostMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        sysMessageService.markRead(id);
        return Result.success();
    }

    /**
     * 全部标为已读
     *
     * @return 操作结果
     */
    @PostMapping("/read-all")
    public Result<Void> markAllRead() {
        sysMessageService.markAllRead();
        return Result.success();
    }

    /**
     * 清空个人已读消息
     *
     * @return 操作结果
     */
    @DeleteMapping("/clear-read")
    public Result<Void> clearRead() {
        sysMessageService.clearRead();
        return Result.success();
    }

    /**
     * Ctrl+K 快捷检索消息
     *
     * @param keyword 关键词，可为空
     * @return 快捷检索结果
     */
    @GetMapping("/quick-search")
    public Result<List<QuickSearchVO>> quickSearch(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(sysMessageService.quickSearch(keyword));
    }
}
