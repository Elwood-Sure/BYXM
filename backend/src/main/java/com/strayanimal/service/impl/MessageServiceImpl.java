package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.entity.Message;
import com.strayanimal.entity.User;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.MessageMapper;
import com.strayanimal.mapper.UserMapper;
import com.strayanimal.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private final UserMapper userMapper;

    @Override
    public Page<Message> queryUserMessages(Long userId, String type, Integer isRead, int page, int size) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(StringUtils.hasText(type), Message::getType, type)
                .eq(isRead != null, Message::getIsRead, isRead)
                .orderByDesc(Message::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public int getUnreadCount(Long userId) {
        Long count = lambdaQuery()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0)
                .count();
        return count.intValue();
    }

    @Override
    public Message getMessageDetail(Long userId, Long id) {
        Message message = getById(id);
        if (message == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "消息不存在");
        }
        if (!message.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人的消息");
        }
        return message;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long userId, Long id) {
        Message message = getById(id);
        if (message == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "消息不存在");
        }
        if (!message.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人的消息");
        }
        if (message.getIsRead() != null && message.getIsRead() == 1) {
            return;
        }
        message.setIsRead(1);
        updateById(message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllAsRead(Long userId) {
        lambdaUpdate()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0)
                .set(Message::getIsRead, 1)
                .update();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long userId, Long id) {
        Message message = getById(id);
        if (message == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "消息不存在");
        }
        if (!message.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权删除他人的消息");
        }
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendMessage(Long userId, String title, String content, String type, Long relatedId, String relatedType) {
        Message message = new Message();
        message.setUserId(userId);
        message.setTitle(title);
        message.setContent(content);
        message.setType(type);
        message.setRelatedId(relatedId);
        message.setRelatedType(relatedType);
        message.setIsRead(0);
        save(message);
        log.info("发送消息: userId={}, title={}, type={}", userId, title, type);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendBatchMessage(List<Long> userIds, String title, String content, String type) {
        if (CollectionUtils.isEmpty(userIds)) {
            return;
        }
        List<Message> messages = userIds.stream()
                .filter(userId -> userId != null)
                .map(userId -> {
                    Message message = new Message();
                    message.setUserId(userId);
                    message.setTitle(title);
                    message.setContent(content);
                    message.setType(type);
                    message.setIsRead(0);
                    return message;
                })
                .collect(Collectors.toList());
        if (!messages.isEmpty()) {
            saveBatch(messages);
        }
        log.info("批量发送消息: userCount={}, title={}, type={}", userIds.size(), title, type);
    }
}
