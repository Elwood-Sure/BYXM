package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.Message;

import java.util.List;

public interface MessageService extends IService<Message> {

    /**
     * 分页查询用户消息
     */
    Page<Message> queryUserMessages(Long userId, String type, Integer isRead, int page, int size);

    /**
     * 获取未读消息数
     */
    int getUnreadCount(Long userId);

    /**
     * 获取消息详情（校验归属权）
     */
    Message getMessageDetail(Long userId, Long id);

    /**
     * 标记单条已读
     */
    void markAsRead(Long userId, Long id);

    /**
     * 标记全部已读
     */
    void markAllAsRead(Long userId);

    /**
     * 删除消息
     */
    void deleteMessage(Long userId, Long id);

    /**
     * 发送消息
     */
    void sendMessage(Long userId, String title, String content, String type, Long relatedId, String relatedType);

    /**
     * 批量发送消息
     */
    void sendBatchMessage(List<Long> userIds, String title, String content, String type);
}
