package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.MessagePublishDTO;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysMessage;
import com.easydata.entity.SysMessageRead;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserRole;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysMessageMapper;
import com.easydata.mapper.SysMessageReadMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserRoleMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.SysMessageService;
import com.easydata.vo.MessageManageVO;
import com.easydata.vo.MyMessagesVO;
import com.easydata.vo.QuickSearchVO;
import com.easydata.vo.UserNoticeVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 站内消息通知服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysMessageServiceImpl extends ServiceImpl<SysMessageMapper, SysMessage> implements SysMessageService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SysMessageReadMapper sysMessageReadMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysDeptMapper sysDeptMapper;
    private final ObjectMapper objectMapper;

    public SysMessageServiceImpl(SysMessageReadMapper sysMessageReadMapper,
                                 SysUserMapper sysUserMapper,
                                 SysUserRoleMapper sysUserRoleMapper,
                                 SysDeptMapper sysDeptMapper,
                                 ObjectMapper objectMapper) {
        this.sysMessageReadMapper = sysMessageReadMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public IPage<MessageManageVO> pageMessages(Page<MessageManageVO> page, String keyword, String category, String status) {
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(SysMessage::getTitle, keyword.trim());
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(SysMessage::getCategory, category.trim());
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(SysMessage::getStatus, status.trim());
        }
        wrapper.orderByDesc(SysMessage::getCreateTime).orderByDesc(SysMessage::getId);

        Page<SysMessage> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<SysMessage> result = page(entityPage, wrapper);

        Page<MessageManageVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(assembleManageVOs(result.getRecords()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MessageManageVO publishMessage(MessagePublishDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        String targetType = StringUtils.hasText(dto.getTargetType()) ? dto.getTargetType().trim().toLowerCase() : "all";
        Set<Long> recipientIds = resolveRecipients(targetType, dto.getTargetIds());

        SysMessage msg = new SysMessage();
        msg.setTitle(dto.getTitle().trim());
        msg.setContent(dto.getContent().trim());
        msg.setCategory(StringUtils.hasText(dto.getCategory()) ? dto.getCategory().trim() : "notice");
        msg.setTargetType(targetType);
        msg.setTargetIds(toJsonQuietly(dto.getTargetIds()));
        msg.setTargetLabel(StringUtils.hasText(dto.getTargetLabel()) ? dto.getTargetLabel().trim() : defaultTargetLabel(targetType));
        msg.setSenderId(loginUser.getUserId());
        msg.setSenderName(loginUser.getRealName());
        msg.setActionPath(StringUtils.hasText(dto.getActionPath()) ? dto.getActionPath().trim() : "/message");
        msg.setStatus("sent");
        save(msg);

        fanOutReadRecords(msg.getId(), recipientIds);
        return assembleManageVOs(Collections.singletonList(msg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendSystemNotification(String title,
                                       String content,
                                       String category,
                                       Collection<Long> userIds,
                                       String actionPath) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long uid : userIds) {
            if (uid != null && uid > 0) {
                uniqueIds.add(uid);
            }
        }
        if (uniqueIds.isEmpty()) {
            return;
        }
        SysMessage msg = new SysMessage();
        msg.setTitle(title);
        msg.setContent(content);
        msg.setCategory(StringUtils.hasText(category) ? category : "notice");
        msg.setTargetType("user");
        msg.setTargetIds(toJsonQuietly(new ArrayList<>(uniqueIds)));
        msg.setTargetLabel("定向通知(" + uniqueIds.size() + "人)");
        msg.setSenderId(0L);
        msg.setSenderName("系统通知");
        msg.setActionPath(StringUtils.hasText(actionPath) ? actionPath : "/message");
        msg.setStatus("sent");
        save(msg);

        fanOutReadRecords(msg.getId(), uniqueIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MessageManageVO withdrawMessage(Long id) {
        SysMessage msg = requireMessage(id);
        msg.setStatus("withdrawn");
        updateById(msg);
        return assembleManageVOs(Collections.singletonList(msg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MessageManageVO republishMessage(Long id) {
        SysMessage msg = requireMessage(id);
        msg.setStatus("sent");
        updateById(msg);
        return assembleManageVOs(Collections.singletonList(msg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMessage(Long id) {
        sysMessageReadMapper.delete(new LambdaQueryWrapper<SysMessageRead>().eq(SysMessageRead::getMessageId, id));
        removeById(id);
    }

    @Override
    public MyMessagesVO listMyMessages() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<SysMessageRead> reads = sysMessageReadMapper.selectList(new LambdaQueryWrapper<SysMessageRead>()
                .eq(SysMessageRead::getUserId, userId)
                .eq(SysMessageRead::getIsCleared, 0)
                .orderByDesc(SysMessageRead::getCreateTime)
                .last("LIMIT 100"));
        if (reads.isEmpty()) {
            return new MyMessagesVO(new ArrayList<>());
        }
        Set<Long> msgIds = new LinkedHashSet<>();
        for (SysMessageRead r : reads) {
            msgIds.add(r.getMessageId());
        }
        Map<Long, SysMessage> msgMap = new HashMap<>();
        for (SysMessage m : listByIds(msgIds)) {
            if ("sent".equalsIgnoreCase(m.getStatus())) {
                msgMap.put(m.getId(), m);
            }
        }
        List<UserNoticeVO> notices = new ArrayList<>();
        for (SysMessageRead r : reads) {
            SysMessage m = msgMap.get(r.getMessageId());
            if (m == null) {
                continue;
            }
            UserNoticeVO vo = new UserNoticeVO();
            vo.setId(m.getId());
            vo.setTitle(m.getTitle());
            String content = m.getContent() == null ? "" : m.getContent();
            vo.setSummary(content.length() > 80 ? content.substring(0, 80) + "..." : content);
            vo.setContent(content);
            vo.setCategory(m.getCategory());
            vo.setSenderName(m.getSenderName());
            vo.setCreateTime(m.getCreateTime());
            vo.setRead(Integer.valueOf(1).equals(r.getIsRead()));
            vo.setActionPath(m.getActionPath());
            notices.add(vo);
        }
        return new MyMessagesVO(notices);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long messageId) {
        Long userId = SecurityUtils.getCurrentUserId();
        sysMessageReadMapper.update(null, new LambdaUpdateWrapper<SysMessageRead>()
                .eq(SysMessageRead::getMessageId, messageId)
                .eq(SysMessageRead::getUserId, userId)
                .eq(SysMessageRead::getIsRead, 0)
                .set(SysMessageRead::getIsRead, 1)
                .set(SysMessageRead::getReadTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        sysMessageReadMapper.update(null, new LambdaUpdateWrapper<SysMessageRead>()
                .eq(SysMessageRead::getUserId, userId)
                .eq(SysMessageRead::getIsRead, 0)
                .set(SysMessageRead::getIsRead, 1)
                .set(SysMessageRead::getReadTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        sysMessageReadMapper.update(null, new LambdaUpdateWrapper<SysMessageRead>()
                .eq(SysMessageRead::getUserId, userId)
                .eq(SysMessageRead::getIsRead, 1)
                .eq(SysMessageRead::getIsCleared, 0)
                .set(SysMessageRead::getIsCleared, 1));
    }

    @Override
    public List<QuickSearchVO> quickSearch(String keyword) {
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMessage::getStatus, "sent");
        if (StringUtils.hasText(keyword)) {
            wrapper.like(SysMessage::getTitle, keyword.trim());
        }
        wrapper.orderByDesc(SysMessage::getCreateTime).last("LIMIT 5");
        List<QuickSearchVO> results = new ArrayList<>();
        for (SysMessage m : list(wrapper)) {
            QuickSearchVO vo = new QuickSearchVO();
            vo.setId(m.getId());
            vo.setTitle(m.getTitle());
            String timeStr = m.getCreateTime() == null ? "" : m.getCreateTime().format(DT_FMT);
            vo.setSubtitle((m.getTargetLabel() == null ? "" : m.getTargetLabel()) + " · " + timeStr);
            vo.setPath("/message");
            vo.setQuery(Map.of("keyword", m.getTitle()));
            results.add(vo);
        }
        return results;
    }

    private SysMessage requireMessage(Long id) {
        SysMessage msg = getById(id);
        if (msg == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "消息不存在");
        }
        return msg;
    }

    private Set<Long> resolveRecipients(String targetType, List<Long> targetIds) {
        Set<Long> userIds = new LinkedHashSet<>();
        switch (targetType) {
            case "dept":
                if (targetIds != null && !targetIds.isEmpty()) {
                    for (SysUser u : sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                            .in(SysUser::getDeptId, targetIds)
                            .eq(SysUser::getStatus, 1))) {
                        userIds.add(u.getId());
                    }
                }
                break;
            case "role":
                if (targetIds != null && !targetIds.isEmpty()) {
                    for (SysUserRole ur : sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                            .in(SysUserRole::getRoleId, targetIds))) {
                        userIds.add(ur.getUserId());
                    }
                }
                break;
            case "user":
                if (targetIds != null) {
                    userIds.addAll(targetIds);
                }
                break;
            default:
                for (SysUser u : sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getStatus, 1))) {
                    userIds.add(u.getId());
                }
                break;
        }
        if (userIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, 1))) {
                userIds.add(u.getId());
            }
        }
        return userIds;
    }

    private void fanOutReadRecords(Long messageId, Set<Long> userIds) {
        for (Long uid : userIds) {
            SysMessageRead read = new SysMessageRead();
            read.setMessageId(messageId);
            read.setUserId(uid);
            read.setIsRead(0);
            read.setIsCleared(0);
            sysMessageReadMapper.insert(read);
        }
    }

    private List<MessageManageVO> assembleManageVOs(List<SysMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> msgIds = new ArrayList<>();
        for (SysMessage m : messages) {
            msgIds.add(m.getId());
        }
        List<SysMessageRead> allReads = sysMessageReadMapper.selectList(
                new LambdaQueryWrapper<SysMessageRead>().in(SysMessageRead::getMessageId, msgIds));
        Map<Long, List<SysMessageRead>> readsByMsg = new HashMap<>();
        Set<Long> unreadUserIds = new LinkedHashSet<>();
        for (SysMessageRead r : allReads) {
            readsByMsg.computeIfAbsent(r.getMessageId(), k -> new ArrayList<>()).add(r);
            if (!Integer.valueOf(1).equals(r.getIsRead())) {
                unreadUserIds.add(r.getUserId());
            }
        }
        Map<Long, SysUser> userMap = new HashMap<>();
        Set<Long> deptIds = new LinkedHashSet<>();
        if (!unreadUserIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectBatchIds(unreadUserIds)) {
                userMap.put(u.getId(), u);
                if (u.getDeptId() != null) {
                    deptIds.add(u.getDeptId());
                }
            }
        }
        Map<Long, String> deptMap = new HashMap<>();
        if (!deptIds.isEmpty()) {
            for (SysDept d : sysDeptMapper.selectBatchIds(deptIds)) {
                deptMap.put(d.getId(), d.getName());
            }
        }

        List<MessageManageVO> result = new ArrayList<>();
        for (SysMessage m : messages) {
            MessageManageVO vo = new MessageManageVO();
            vo.setId(m.getId());
            vo.setTitle(m.getTitle());
            vo.setContent(m.getContent());
            vo.setCategory(m.getCategory());
            vo.setTargetType(m.getTargetType());
            vo.setTargetLabel(m.getTargetLabel());
            vo.setStatus(m.getStatus());
            vo.setSenderName(m.getSenderName());
            vo.setCreateTime(m.getCreateTime());

            List<SysMessageRead> reads = readsByMsg.getOrDefault(m.getId(), Collections.emptyList());
            int readCount = 0;
            List<MessageManageVO.UnreadUserVO> unreadList = new ArrayList<>();
            for (SysMessageRead r : reads) {
                if (Integer.valueOf(1).equals(r.getIsRead())) {
                    readCount++;
                } else if (unreadList.size() < 20) {
                    SysUser u = userMap.get(r.getUserId());
                    if (u != null) {
                        MessageManageVO.UnreadUserVO uu = new MessageManageVO.UnreadUserVO();
                        uu.setId(u.getId());
                        uu.setName(u.getRealName());
                        uu.setDeptName(deptMap.getOrDefault(u.getDeptId(), ""));
                        unreadList.add(uu);
                    }
                }
            }
            vo.setReadCount(readCount);
            vo.setTotalCount(reads.size());
            vo.setUnreadUsers(unreadList);
            result.add(vo);
        }
        return result;
    }

    private String defaultTargetLabel(String targetType) {
        return switch (targetType) {
            case "dept" -> "指定科室";
            case "role" -> "指定角色";
            case "user" -> "指定成员";
            default -> "全体成员";
        };
    }

    private String toJsonQuietly(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
