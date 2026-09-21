package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.entity.Message;
import com.strayanimal.entity.User;
import com.strayanimal.service.MessageService;
import com.strayanimal.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消息管理（管理端）
 */
@Slf4j
@Tag(name = "消息管理（管理端）")
@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminMessageController {

    private final MessageService messageService;
    private final UserService userService;

    @Operation(summary = "发送系统通知")
    @PostMapping("/send")
    public Result<Void> send(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String content = (String) body.get("content");
        @SuppressWarnings("unchecked")
        List<Long> userIds = (List<Long>) body.get("userIds");

        if (title == null || title.isBlank()) {
            return Result.fail(400, "消息标题不能为空");
        }
        if (content == null || content.isBlank()) {
            return Result.fail(400, "消息内容不能为空");
        }

        if (CollectionUtils.isEmpty(userIds)) {
            // 全量推送：发给所有正常状态的用户
            List<Long> allUserIds = userService.lambdaQuery()
                    .eq(User::getStatus, "正常")
                    .list()
                    .stream()
                    .map(User::getId)
                    .collect(Collectors.toList());
            if (!allUserIds.isEmpty()) {
                messageService.sendBatchMessage(allUserIds, title, content, "SYSTEM");
            }
            log.info("管理端全量推送系统通知: title={}, 用户数={}", title, allUserIds.size());
        } else {
            messageService.sendBatchMessage(userIds, title, content, "SYSTEM");
            log.info("管理端定向发送系统通知: title={}, userIds={}", title, userIds);
        }
        return Result.ok();
    }

    @Operation(summary = "分页查询所有消息")
    @GetMapping
    public Result<PageResult<Message>> list(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String type,
                                            @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(type != null && !type.isBlank(), Message::getType, type)
                .eq(userId != null, Message::getUserId, userId)
                .orderByDesc(Message::getCreateTime);
        Page<Message> messagePage = messageService.page(new Page<>(page, size), wrapper);
        return Result.ok(PageResult.of(messagePage));
    }
}
