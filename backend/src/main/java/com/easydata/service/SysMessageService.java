package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.MessagePublishDTO;
import com.easydata.entity.SysMessage;
import com.easydata.vo.MessageManageVO;
import com.easydata.vo.MyMessagesVO;
import com.easydata.vo.QuickSearchVO;

import java.util.Collection;
import java.util.List;

/**
 * 站内消息通知服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysMessageService extends IService<SysMessage> {

    /**
     * 管理端分页查询全部站内消息（含已读进度与未读人员样本）
     *
     * @param page     分页参数
     * @param keyword  标题关键词，可为空
     * @param category 分类，可为空
     * @param status   状态，可为空
     * @return 消息管理分页结果
     */
    IPage<MessageManageVO> pageMessages(Page<MessageManageVO> page, String keyword, String category, String status);

    /**
     * 定向发布站内消息并分发接收人阅读记录
     *
     * @param dto 发布入参
     * @return 发布后的消息视图
     */
    MessageManageVO publishMessage(MessagePublishDTO dto);

    /**
     * 系统内部定向发送站内通知（供审批流、导出、归档模块调用）
     *
     * @param title      标题
     * @param content    正文
     * @param category   分类：notice/todo/announcement
     * @param userIds    目标接收用户ID集合
     * @param actionPath 点击跳转路径
     */
    void sendSystemNotification(String title, String content, String category, Collection<Long> userIds, String actionPath);

    /**
     * 撤回已发布消息
     *
     * @param id 消息ID
     * @return 更新后的消息视图
     */
    MessageManageVO withdrawMessage(Long id);

    /**
     * 重新发布已撤回消息
     *
     * @param id 消息ID
     * @return 更新后的消息视图
     */
    MessageManageVO republishMessage(Long id);

    /**
     * 删除消息及关联阅读记录
     *
     * @param id 消息ID
     */
    void removeMessage(Long id);

    /**
     * 查询当前登录用户的消息列表（供顶栏小铃铛与个人消息收件箱使用）
     *
     * @return 我的消息包装视图
     */
    MyMessagesVO listMyMessages();

    /**
     * 标记单条消息为已读
     *
     * @param messageId 消息ID
     */
    void markRead(Long messageId);

    /**
     * 标记当前用户全部未读消息为已读
     */
    void markAllRead();

    /**
     * 清空当前用户个人列表中已读消息
     */
    void clearRead();

    /**
     * Ctrl+K 快捷检索消息
     *
     * @param keyword 关键词
     * @return 匹配结果列表
     */
    List<QuickSearchVO> quickSearch(String keyword);
}
