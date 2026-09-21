package com.strayanimal.controller.user;

import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.Result;
import com.strayanimal.dto.PasswordUpdateDTO;
import com.strayanimal.entity.User;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户接口")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class UserController {

    private final UserService userService;

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/profile")
    public Result<User> profile() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.ok(userService.getUserById(userId));
    }

    @Operation(summary = "编辑个人信息")
    @PutMapping("/profile")
    public Result<User> updateProfile(@RequestBody User user) {
        Long userId = SecurityUtil.getCurrentUserId();
        // 禁止更新角色、状态、密码
        user.setId(userId);
        user.setRole(null);
        user.setStatus(null);
        user.setPassword(null);
        return Result.ok(userService.updateUser(userId, user));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordUpdateDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        userService.updatePassword(userId, dto.getOldPassword(), dto.getNewPassword());
        return Result.ok();
    }
}