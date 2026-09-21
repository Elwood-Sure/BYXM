package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.entity.Message;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "消息通知接口")
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @Operation(summary = "分页查询消息")
    @GetMapping
    public Result<PageResult<Message>> list(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String type,
                                            @RequestParam(required = false) Integer isRead) {
        Long userId = SecurityUtil.getCurrentUserId();
        Page<Message> messagePage = messageService.queryUserMessages(userId, type, isRead, page, size);
        return Result.ok(PageResult.of(messagePage));
    }

    @Operation(summary = "获取未读消息数")
    @GetMapping("/unread-count")
    public Result<Integer> unreadCount() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.ok(messageService.getUnreadCount(userId));
    }

    @Operation(summary = "消息详情（自动标记已读）")
    @GetMapping("/{id}")
    public Result<Message> detail(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        Message message = messageService.getMessageDetail(userId, id);
        // 自动标记已读
        if (message.getIsRead() == null || message.getIsRead() == 0) {
            messageService.markAsRead(userId, id);
            message.setIsRead(1);
        }
        return Result.ok(message);
    }

    @Operation(summary = "标记单条已读")
    @PatchMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        messageService.markAsRead(userId, id);
        return Result.ok();
    }

    @Operation(summary = "标记全部已读")
    @PatchMapping("/read-all")
    public Result<Void> markAllAsRead() {
        Long userId = SecurityUtil.getCurrentUserId();
        messageService.markAllAsRead(userId);
        return Result.ok();
    }

    @Operation(summary = "删除消息")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        messageService.deleteMessage(userId, id);
        return Result.ok();
    }
}
