package com.strayanimal.controller.user;

import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.service.HomeVisitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "家访任务（工作人员）")
@RestController
@RequestMapping("/api/home-visits")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class HomeVisitController {

    private final HomeVisitService homeVisitService;

    @Operation(summary = "可报名的家访")
    @GetMapping("/open")
    public Result<PageResult<Map<String, Object>>> open(@RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return Result.ok(PageResult.of(homeVisitService.queryOpenVisits(page, size)));
    }

    @Operation(summary = "我的家访任务")
    @GetMapping("/my")
    public Result<Map<String, Object>> my() {
        return Result.ok(homeVisitService.queryMyTasks());
    }

    @Operation(summary = "报名参加家访")
    @PostMapping("/{applyId}/signup")
    public Result<Void> signup(@PathVariable Long applyId) {
        homeVisitService.signup(applyId);
        return Result.ok();
    }

    @Operation(summary = "取消报名")
    @DeleteMapping("/{applyId}/signup")
    public Result<Void> cancel(@PathVariable Long applyId) {
        homeVisitService.cancelSignup(applyId);
        return Result.ok();
    }

    @Operation(summary = "录入家访结果（参与人）")
    @PostMapping("/{applyId}/result")
    public Result<Void> result(@PathVariable Long applyId,
                               @RequestBody java.util.Map<String, Object> body) {
        boolean passed = Boolean.TRUE.equals(body.get("passed"));
        String note = body.get("note") != null ? String.valueOf(body.get("note")) : null;
        homeVisitService.submitVisitResult(applyId, passed, note);
        return Result.ok();
    }
}
