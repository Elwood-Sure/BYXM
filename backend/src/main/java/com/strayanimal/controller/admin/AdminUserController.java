package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.StatusUpdateDTO;
import com.strayanimal.entity.User;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "用户管理（管理端）")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminUserController {

    private final UserService userService;
    private final ExportService exportService;

    @Operation(summary = "用户列表")
    @GetMapping
    public Result<PageResult<User>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        Page<User> result = userService.queryUserPage(page, size, keyword);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "导出用户Excel")
    @GetMapping("/export")
    public void exportUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) java.time.LocalDateTime startTime,
            @RequestParam(required = false) java.time.LocalDateTime endTime,
            HttpServletResponse response) {
        exportService.exportUsers(response, keyword, startTime, endTime);
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{id}")
    public Result<User> detail(@PathVariable Long id) {
        return Result.ok(userService.getUserById(id));
    }

    @Operation(summary = "禁用/启用用户")
    @PatchMapping("/{id}/status")
    @LogOperation(action = "禁启用用户", targetType = "user")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateDTO dto) {
        userService.updateUserStatus(id, dto.getStatus());
        return Result.ok("用户状态更新成功", null);
    }

    @Operation(summary = "重置用户密码")
    @PutMapping("/{id}/reset-password")
    @LogOperation(action = "重置用户密码", targetType = "user")
    @RequireRole({"SUPER_ADMIN"})
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String newPassword = body.get("newPassword");
        userService.resetUserPassword(id, newPassword);
        return Result.ok("密码重置成功", null);
    }

    @Operation(summary = "新增管理员")
    @PostMapping("/admin")
    @LogOperation(action = "新增管理员", targetType = "user")
    @RequireRole({"SUPER_ADMIN"})
    public Result<User> createAdmin(@RequestBody Map<String, Object> body) {
        User user = new User();
        user.setUsername((String) body.get("username"));
        user.setPhone((String) body.get("phone"));
        user.setEmail((String) body.get("email"));
        user.setRole((String) body.get("role"));
        String password = (String) body.get("password");
        return Result.ok(userService.createAdmin(user, password));
    }

    @Operation(summary = "删除用户（逻辑删除）")
    @DeleteMapping("/{id}")
    @LogOperation(action = "删除用户", targetType = "user")
    @RequireRole({"SUPER_ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok("用户已删除", null);
    }

    @Operation(summary = "批量更新用户状态")
    @PostMapping("/batch/status")
    @LogOperation(action = "批量更新用户状态", targetType = "user")
    public Result<Void> batchUpdateStatus(@Valid @RequestBody BatchOperationDTO dto) {
        userService.batchUpdateStatus(dto.getIds(), dto.getStatus());
        return Result.ok();
    }

    @Operation(summary = "批量删除用户")
    @PostMapping("/batch/remove")
    @LogOperation(action = "批量删除用户", targetType = "user")
    @RequireRole({"SUPER_ADMIN"})
    public Result<Void> batchRemove(@Valid @RequestBody BatchOperationDTO dto) {
        userService.batchRemove(dto.getIds());
        return Result.ok();
    }
}
