# 全量缺陷修复 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use compose:subagent (recommended) or compose:execute to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 清零 `docs/compose/reports/2026-08-16-code-audit.md` 中 45 条问题（含审查后新发现的 agreement 接口缺失），保持 API 契约兼容、最小改动。

**Architecture:** 按模块聚类推进：后端安全/核心 → 后端业务/规范 → admin 前端 → h5/pc 共用 → h5 专属 → portal/杂项 → 全量构建回归。状态流转用条件更新防并发，不改表结构。

**Tech Stack:** Java 17 / SpringBoot 3.2.5 / MyBatis-Plus / Redis / Vue 3 / Vite / Element Plus / Vant

## Global Constraints

- **API 兼容**：不改 URL、请求/响应字段名、分页结构 `{total,page,size,records}`
- **最小改动**：不做 packages/shared 完整抽取；不改表结构（唯一索引除外，需 sql 脚本）
- **不过度工程化**（CLAUDE.md）：毕业设计优先功能完整可用
- **统一响应** `Result<T>`；业务异常走 `GlobalExceptionHandler`；DTO 用 Jakarta Validation
- **禁止**硬编码密钥/密码/API 地址；`.env` 不提交
- **前端** token 存 `localStorage`（key 见 Task 11）；`VITE_API_BASE_URL` 走 `.env`
- 错误码：保留 `BIZ_CONFLICT=4001`；FileException 改独立码段 `4002`
- 每个 Task 结束必须 `mvn compile` 或 `npm run build` 通过后再 commit

## File Structure

```
backend/src/main/java/com/strayanimal/
  common/          # Result, ErrorCode, LoginAttemptService, VerificationCodeService, CaptchaService
  config/          # SecurityConfig, MybatisPlusConfig, CorsConfig
  controller/      # user/, admin/
  security/        # JwtUtil, JwtAuthenticationFilter, JwtTokenManager
  service/impl/    # *ServiceImpl
frontend-admin/src/   # views/admin/*, components/Pagination.vue, api/request.js
frontend-h5/src/      # router, views/animal/*, utils/sanitize.js, utils/auth.js
frontend-pc/src/      # router, views/agreement/*, utils/sanitize.js, utils/auth.js
frontend-portal/src/  # App.vue
sql/                  # add-phone-unique.sql（新增）
```

---

### Task 1: 系统配置公开面收紧 + 补齐 agreement 接口（P0-1, 附带新发现）

**Covers:** S4.1, S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/service/SystemConfigService.java`
- Modify: `backend/src/main/java/com/strayanimal/service/impl/SystemConfigServiceImpl.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/user/ConfigController.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/admin/AdminConfigController.java`
- Create: `backend/src/main/java/com/strayanimal/dto/ConfigUpdateDTO.java`

**Interfaces:**
- Produces: `Map<String,String> getPublicConfigMap()`；`String getAgreementContent(String type)`；管理端 upsert 仅接受白名单 key

**背景：** `/api/config/all` 当前 `getAllConfigMap()` 全表返回。前端实际读取的公开 key（about 页/设置页）：
`site_name, site_description, default_avatar, contact_phone, contact_email, address, icp, enable_register, adoption_notice, rescue_notice` 及别名 `platformName, version, description, contactPhone, contactEmail, contactAddress, icpRecord, siteName, platformDesc, phone, email`。协议文案 key：`agreement_user`, `agreement_privacy`。前端已调用 `GET /api/config/agreement/{type}` 但**后端无此接口**，协议页只能显示兜底文案。

- [ ] **Step 1: 定义公开 key 白名单并实现 getPublicConfigMap**

在 `SystemConfigService.java` 增加方法声明：

```java
    /** 仅返回可公开的配置（站点展示类），供匿名接口使用 */
    Map<String, String> getPublicConfigMap();

    /** 用户协议/隐私政策正文；type 为 user|privacy，无配置返回 null */
    String getAgreementContent(String type);
```

在 `SystemConfigServiceImpl.java` 增加（放在 `getAllConfigMap` 之后）：

```java
    /** 公开配置 key 白名单：站点展示/协议/功能开关；其余 key 不得匿名读取 */
    private static final java.util.Set<String> PUBLIC_CONFIG_KEYS = java.util.Set.of(
            "site_name", "site_description", "default_avatar",
            "contact_phone", "contact_email", "address", "icp",
            "enable_register", "adoption_notice", "rescue_notice",
            "agreement_user", "agreement_privacy",
            // 前端 about 页兼容别名
            "platformName", "siteName", "version", "description", "platformDesc",
            "contactPhone", "contactEmail", "contactAddress", "icpRecord",
            "phone", "email"
    );

    /** 管理端允许写入的 key 白名单（与设置页表单一致） */
    private static final java.util.Set<String> WRITABLE_CONFIG_KEYS = java.util.Set.of(
            "site_name", "site_description", "default_avatar",
            "contact_phone", "contact_email", "address", "icp",
            "enable_register", "adoption_notice", "rescue_notice",
            "agreement_user", "agreement_privacy"
    );

    @Override
    public Map<String, String> getPublicConfigMap() {
        Map<String, String> all = getAllConfigMap();
        Map<String, String> pub = new HashMap<>();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (PUBLIC_CONFIG_KEYS.contains(e.getKey())) {
                pub.put(e.getKey(), e.getValue());
            }
        }
        return pub;
    }

    @Override
    public String getAgreementContent(String type) {
        String key = "privacy".equals(type) ? "agreement_privacy" : "agreement_user";
        return getConfigValue(key);
    }
```

- [ ] **Step 2: updateConfig 校验可写 key**

将 `updateConfig` 开头的空 key 校验改为：

```java
        if (key == null || key.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置键不能为空");
        }
        if (!WRITABLE_CONFIG_KEYS.contains(key)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的配置键: " + key);
        }
```

- [ ] **Step 3: 公开接口只返回公开配置 + 补 agreement 路由**

替换 `ConfigController.java` 全文为：

```java
package com.strayanimal.controller.user;

import com.strayanimal.common.Result;
import com.strayanimal.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统配置公开接口（仅暴露展示类配置）
 */
@Tag(name = "系统配置（公开）")
@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private final SystemConfigService systemConfigService;

    @Operation(summary = "获取公开配置")
    @GetMapping("/all")
    public Result<Map<String, String>> getAllConfig() {
        return Result.ok(systemConfigService.getPublicConfigMap());
    }

    @Operation(summary = "获取用户协议/隐私政策")
    @GetMapping("/agreement/{type}")
    public Result<String> getAgreement(@PathVariable String type) {
        return Result.ok(systemConfigService.getAgreementContent(type));
    }
}
```

- [ ] **Step 4: 管理端更新入参改 DTO（字段名保持 value）**

创建 `dto/ConfigUpdateDTO.java`：

```java
package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ConfigUpdateDTO {
    @NotBlank(message = "配置值不能为空")
    private String value;
}
```

`AdminConfigController.updateConfig` 签名改为：

```java
    public Result<Void> updateConfig(@PathVariable String key, @Valid @RequestBody ConfigUpdateDTO body) {
        systemConfigService.updateConfig(key, body.getValue());
        return Result.ok("配置更新成功", null);
    }
```

（`batch` 的 `Map<String,String>` 入参保留——键即配置 key、值为字符串，结构兼容；校验在 Service 白名单完成。）

- [ ] **Step 5: 编译验证**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/strayanimal/service/SystemConfigService.java \
  backend/src/main/java/com/strayanimal/service/impl/SystemConfigServiceImpl.java \
  backend/src/main/java/com/strayanimal/controller/user/ConfigController.java \
  backend/src/main/java/com/strayanimal/controller/admin/AdminConfigController.java \
  backend/src/main/java/com/strayanimal/dto/ConfigUpdateDTO.java
git commit -m "fix(security): restrict public config to whitelist and add agreement API"
```

---

### Task 2: JWT 回库校验 + refresh 令牌轮换（P0-2）

**Covers:** S4.2, S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/security/JwtAuthenticationFilter.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/user/AuthController.java`
- Modify: `backend/src/main/java/com/strayanimal/service/impl/UserServiceImpl.java`（禁用/改密/改角色时失效缓存）
- Create: `backend/src/main/java/com/strayanimal/security/UserAuthCache.java`

**Interfaces:**
- Produces: `UserAuthCache.get(Long userId)` → `AuthUser(id, username, role, status)`；`UserAuthCache.evict(Long userId)`
- Filter 用库中 role 覆盖 claims role；status≠正常 → 401

- [ ] **Step 1: 创建用户鉴权缓存（回查 + Redis 短 TTL）**

新建 `security/UserAuthCache.java`：

```java
package com.strayanimal.security;

import com.strayanimal.entity.User;
import com.strayanimal.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 鉴权用用户状态缓存：JWT 过滤器回查用户状态/角色，避免每请求打库。
 * 仅缓存 60s；禁用/改密/改角色后必须 evict。
 */
@Component
@RequiredArgsConstructor
public class UserAuthCache {

    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String KEY_PREFIX = "auth:user:";
    private static final long TTL_SECONDS = 60;

    public User get(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            String cached = redisTemplate.opsForValue().get(KEY_PREFIX + userId);
            if ("__NONE__".equals(cached)) {
                return null;
            }
            // 缓存仅作存在性加速；角色/状态仍以库为准时可直接查库。
            // 毕业设计规模下直接查库 + 空值缓存即可。
        } catch (Exception ignored) {
            // Redis 不可用时降级直查库
        }
        User user = userMapper.selectById(userId);
        try {
            if (user == null) {
                redisTemplate.opsForValue().set(KEY_PREFIX + userId, "__NONE__", TTL_SECONDS, TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(KEY_PREFIX + userId, String.valueOf(user.getId()), TTL_SECONDS, TimeUnit.SECONDS);
            }
        } catch (Exception ignored) {
        }
        return user;
    }

    public void evict(Long userId) {
        if (userId == null) {
            return;
        }
        try {
            redisTemplate.delete(KEY_PREFIX + userId);
        } catch (Exception ignored) {
        }
    }
}
```

- [ ] **Step 2: 过滤器回库校验状态与角色**

在 `JwtAuthenticationFilter` 注入 `UserAuthCache`，替换成功解析 claims 后的赋值段（约 83–94 行）为：

```java
        try {
            Long userId = jwtUtil.getUserIdFromToken(token);
            io.jsonwebtoken.Claims claims = jwtUtil.parseToken(token);
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);

            // 回查用户：禁用/删除/降权后旧 token 立即失效（相对 24h 过期）
            com.strayanimal.entity.User dbUser = userAuthCache.get(userId);
            if (dbUser == null || !"正常".equals(dbUser.getStatus())) {
                if (publicPath) {
                    filterChain.doFilter(request, response);
                } else {
                    responseUnauthorized(response, "账号不可用，请重新登录");
                }
                return;
            }
            // 角色以库为准，防止降权后旧 token 仍带高角色
            role = dbUser.getRole();
            username = dbUser.getUsername();
            userId = dbUser.getId();

            SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, Collections.singleton(authority));
            authentication.setDetails(username);

            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug("JWT 认证成功: userId={}, username={}, role={}", userId, username, role);
        } catch (Exception e) {
            log.error("JWT 认证失败: ", e);
            if (publicPath) {
                filterChain.doFilter(request, response);
            } else {
                responseUnauthorized(response, "token解析失败");
            }
            return;
        }
```

并在类字段区增加：

```java
    private final UserAuthCache userAuthCache;
```

（`@RequiredArgsConstructor` 会自动注入。）

- [ ] **Step 3: refresh 轮换并作废旧 token**

`AuthController.refresh` 改为：

```java
    @Operation(summary = "刷新Token")
    @GetMapping("/refresh")
    public Result<String> refresh(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期，请重新登录");
        }
        // 回查用户，禁用账号不可续期
        com.strayanimal.entity.User user = userService.getById(userId);
        if (user == null || !"正常".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不可用，请重新登录");
        }
        String oldToken = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            oldToken = authorization.substring(7);
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        jwtTokenManager.register(token);
        // 轮换：旧 token 立即失效
        if (oldToken != null) {
            jwtTokenManager.blacklist(oldToken);
        }
        return Result.ok(token);
    }
```

- [ ] **Step 4: 用户状态/角色/密码变更时失效缓存**

在 `UserServiceImpl` 构造注入 `UserAuthCache userAuthCache`，并在 `updateUserStatus`、`updatePassword`、`updateUserRole`（或修改角色的方法）、`deleteUser`、`batchDeleteUsers` 成功后调用 `userAuthCache.evict(id)`。

示例——`updateUserStatus` 末尾（`updateById` 之后）：

```java
        userAuthCache.evict(id);
```

- [ ] **Step 5: 编译验证**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/strayanimal/security/UserAuthCache.java \
  backend/src/main/java/com/strayanimal/security/JwtAuthenticationFilter.java \
  backend/src/main/java/com/strayanimal/controller/user/AuthController.java \
  backend/src/main/java/com/strayanimal/service/impl/UserServiceImpl.java
git commit -m "fix(security): validate user status/role from DB and rotate token on refresh"
```

---

### Task 3: 后端安全加固包（P1-4/5/6/7/8, P2-6, P2-11）

**Covers:** S1, S4.5

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/controller/user/AuthController.java`（getClientIp + send-code）
- Modify: `backend/src/main/java/com/strayanimal/common/LoginAttemptService.java`
- Modify: `backend/src/main/java/com/strayanimal/common/VerificationCodeService.java`
- Modify: `backend/src/main/java/com/strayanimal/dto/PageQuery.java`
- Modify: `backend/src/main/java/com/strayanimal/config/MybatisPlusConfig.java`
- Modify: `backend/src/main/java/com/strayanimal/service/impl/UserServiceImpl.java`（ADMIN 禁 SUPER_ADMIN）
- Modify: `backend/src/main/resources/application-prod.yml`
- Modify: `backend/src/main/java/com/strayanimal/config/CorsConfig.java`
- Modify: `backend/src/main/resources/application.yml`
- Modify: `backend/src/main/java/com/strayanimal/common/CaptchaService.java`

**Interfaces:**
- Produces: `PageQuery.page/size` 带 `@Min/@Max`；`LoginAttemptService.recordFailure` 用 `INCR`

- [ ] **Step 1: XFF 仅在可信代理后信任（P1-4）**

`AuthController.getClientIp` 改为：

```java
    /**
     * 客户端 IP：仅当请求来自本机/容器网络可信代理时才解析 X-Forwarded-For，
     * 避免伪造 XFF 重置登录失败计数。
     */
    private String getClientIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        if (!isTrustedProxy(remote)) {
            return remote;
        }
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xForwardedFor)) {
            int commaIndex = xForwardedFor.indexOf(',');
            if (commaIndex > 0) {
                return xForwardedFor.substring(0, commaIndex).trim();
            }
            return xForwardedFor.trim();
        }
        return remote;
    }

    private boolean isTrustedProxy(String remoteAddr) {
        if (remoteAddr == null) {
            return false;
        }
        // 本机与 Docker 默认网段（nginx 反代）
        return remoteAddr.equals("127.0.0.1")
                || remoteAddr.equals("0:0:0:0:0:0:0:1")
                || remoteAddr.startsWith("172.")
                || remoteAddr.startsWith("192.168.");
    }
```

- [ ] **Step 2: 登录失败计数原子递增（P3-3）**

`LoginAttemptService.recordFailure` 中 `get→parse→set` 改为：

```java
        String key = failKey(username, ip);
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, LOCK_SECONDS, TimeUnit.SECONDS);
        }
        int max = maxFailures;
        int remain = max - (count == null ? max : count.intValue());
        if (count != null && count >= max) {
            redisTemplate.opsForValue().set(lockKey(username, ip), "1", LOCK_SECONDS, TimeUnit.SECONDS);
            return 0;
        }
        return Math.max(remain, 0);
```

（保留方法签名 `int recordFailure(String username, String ip)`；字段名按现有类为准。）

- [ ] **Step 3: 短信发送加 IP 冷却（P1-8）**

`VerificationCodeService.sendVerificationCode` 增加 IP 参数重载或在 Controller 层限制。Controller `sendCode` 改为：

```java
    @Operation(summary = "发送短信验证码")
    @PostMapping("/send-code")
    public Result<Void> sendCode(@RequestBody Map<String, String> body, HttpServletRequest httpRequest) {
        String phone = body.get("phone");
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "手机号格式不正确");
        }
        String ip = getClientIp(httpRequest);
        // IP 维度 60s 冷却，防轮换号码短信轰炸
        String ipKey = "sms:ip:cooldown:" + ip;
        Boolean first = redisTemplate.opsForValue().setIfAbsent(ipKey, "1", 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(first)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "发送过于频繁，请稍后再试");
        }
        verificationCodeService.sendVerificationCode(phone);
        return Result.ok();
    }
```

需要在 `AuthController` 注入 `StringRedisTemplate redisTemplate` 并 `import java.util.concurrent.TimeUnit;`。手机号级 60s 冷却已由 `VerificationCodeService` 现有逻辑保证。

- [ ] **Step 4: 分页上限（P1-5）**

`PageQuery.java` 改为：

```java
package com.strayanimal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PageQuery {

    @Min(value = 1, message = "page 最小为 1")
    private int page = 1;

    @Min(value = 1, message = "size 最小为 1")
    @Max(value = 100, message = "size 最大为 100")
    private int size = 10;
}
```

（删除未使用的 `sortField`/`sortOrder`，即 P3-2 部分。）

`MybatisPlusConfig`：

```java
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(500L);
        interceptor.addInnerInterceptor(pagination);
```

注意：导出 `EXPORT_BATCH_SIZE=2000` 走 `service.page` 会受 maxLimit 影响——导出改用 `list(wrapper)` 分批或设置 `page.setSearchCount` 时用 `Page.setMaxLimit` 单独放开。**最小改动**：`ExportServiceImpl.writeExcelStream` 的 `pageFetcher` 改为对每批 `new Page<>(index, EXPORT_BATCH_SIZE)` 后调用 `page.setMaxLimit(EXPORT_BATCH_SIZE)`（MyBatis-Plus Page 支持实例级 maxLimit 覆盖），或导出改 `list` + 手工 subList。推荐后者更简单：批内 `pageFetcher` 返回的 `Page` 若 records.size() 达批次上限继续，否则结束——保持现逻辑，仅把每批查询改为：

```java
pageIndex -> {
    Page<T> p = new Page<>(pageIndex, EXPORT_BATCH_SIZE);
    p.setMaxLimit(EXPORT_BATCH_SIZE);
    return animalService.page(p, wrapper);
}
```

（`Page.setMaxLimit` 在 MP 3.5.x 可用。）

各 Controller 中 `@Valid PageQuery` 确认已存在；对只收 `page/size` 原始参数的接口（如 MessageController）补 `@Valid` 或手动 `if (size > 100) size = 100`。

- [ ] **Step 5: ADMIN 不得禁用 SUPER_ADMIN（P1-6）**

`UserServiceImpl.updateUserStatus` 在改状态前：

```java
        User target = getById(id);
        if (target == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        String currentRole = SecurityUtil.getCurrentRole();
        if ("ADMIN".equals(currentRole) && "SUPER_ADMIN".equals(target.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作超级管理员账号");
        }
        if ("禁用".equals(status) && "SUPER_ADMIN".equals(target.getRole())) {
            long enabledSuper = count(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, "SUPER_ADMIN")
                    .eq(User::getStatus, "正常"));
            if (enabledSuper <= 1) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不能禁用最后一个可用超级管理员");
            }
        }
```

`batchUpdateStatus` 对 ids 循环同样校验（或先 `listByIds` 后统一判断）。

- [ ] **Step 6: prod 关闭 API 文档（P1-7）**

`application-prod.yml` 中：

```yaml
springdoc:
  api-docs:
    enabled: false
knife4j:
  enable: false
  production: true
```

- [ ] **Step 7: CORS 收紧（P2-6）**

`CorsConfig` 中：

```java
        config.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Accept"));
```

`application.yml` 白名单去掉 `https://example.com`。

- [ ] **Step 8: MyBatis SQL 日志移入 dev（P2-10）**

从 `application.yml` 删除：

```yaml
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

在 `application-dev.yml` 增加上述配置；prod 不配置 log-impl。

- [ ] **Step 9: Captcha 改 SecureRandom（P2-11）**

`CaptchaService` 中所有 `Math.random()` 改为类字段：

```java
    private static final java.security.SecureRandom SECURE_RANDOM = new java.security.SecureRandom();
```

调用处 `Math.random()` → `SECURE_RANDOM.nextDouble()`；随机字符下标用 `SECURE_RANDOM.nextInt(...)`。

- [ ] **Step 10: 编译 + Commit**

Run: `cd backend && mvn -q compile` → SUCCESS

```bash
git add -A backend/src backend/src/main/resources
git commit -m "fix(security): harden pagination, login lockout, SMS rate limit, CORS, and prod docs"
```

---

### Task 4: 动物 status 覆盖与状态白名单（P1-1, P2-3, P2-1）

**Covers:** S4.3, S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/service/impl/AnimalServiceImpl.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/user/AnimalController.java`

**Interfaces:**
- Consumes: `AnimalStatus.AVAILABLE / ADOPTED`（常量以 `common/constant/AnimalStatus.java` 现有值为准，中文「待领养/已领养」）
- Produces: `updateAnimal` 不再覆盖 status；`updateStatus` 白名单校验；公开接口仅待领养

- [ ] **Step 1: updateAnimal 显式保留 status**

`updateAnimal` 中 `BeanUtils.copyProperties(dto, animal); animal.setId(id);` 改为：

```java
        BeanUtils.copyProperties(dto, animal);
        animal.setId(id); // 防止id被覆盖
        // status 不随编辑表单变更，避免 null 覆盖或绕过状态机
        animal.setStatus(getById(id).getStatus());
```

更稳妥写法（避免二次查库）：

```java
        Animal existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        String keepStatus = existing.getStatus();
        BeanUtils.copyProperties(dto, existing);
        existing.setId(id);
        existing.setStatus(keepStatus);
        updateById(existing);
        evictListCache();
        log.info("更新动物: id={}", id);
        return existing;
```

（整段替换原 `updateAnimal` 方法体。）

- [ ] **Step 2: updateStatus / batchUpdateStatus 白名单**

```java
    private void assertAnimalStatus(String status) {
        if (!AnimalStatus.AVAILABLE.equals(status) && !AnimalStatus.ADOPTED.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的动物状态: " + status);
        }
    }
```

`updateStatus` 与 `batchUpdateStatus` 在 `setStatus` 前调用 `assertAnimalStatus(status)`。

（`AnimalStatus` 常量名若为 `AVAILABLE/ADOPTED` 或中文常量，按实际枚举字段对齐。）

- [ ] **Step 3: 公开接口改调 queryPublicPage/getPublicDetail**

`AnimalController.list/detail`：

```java
    public Result<PageResult<Animal>> list(@Valid AnimalPageQuery query) {
        // 公开端仅展示待领养
        query.setStatus(AnimalStatus.AVAILABLE);
        Page<Animal> page = animalService.queryPublicPage(query);
        return Result.ok(PageResult.of(page));
    }

    public Result<Animal> detail(@PathVariable Long id) {
        Animal animal = animalService.getPublicDetail(id);
        return Result.ok(animal);
    }
```

若 `queryPublicPage` 要求查询强制 AVAILABLE 且忽略入参 status，则无需 set；以 `AnimalServiceImpl:170-182` 现有实现为准。`getPublicDetail` 对非待领养返回 null 时 Controller 需抛 404（与详情页「已领养不可申请」语义对齐——**若产品需要已领养仍可看详情**，则 detail 继续用 `getById` 但 list 强制 AVAILABLE）。**决策：list 强制 AVAILABLE；detail 保持 getById（可看历史），仅删除死代码注释或让 queryPublicPage 被 list 真正调用。**

- [ ] **Step 4: 编译 + Commit**

Run: `cd backend && mvn -q compile` → SUCCESS

```bash
git add backend/src/main/java/com/strayanimal/service/impl/AnimalServiceImpl.java \
  backend/src/main/java/com/strayanimal/controller/user/AnimalController.java
git commit -m "fix(animal): preserve status on edit and enforce status whitelist"
```

---

### Task 5: 注册手机号唯一 + 消息 DTO + Map 收敛（P1-2, P1-3, P2-7）

**Covers:** S1, S4.8

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/service/impl/UserServiceImpl.java`
- Create: `sql/add-phone-unique.sql`
- Create: `backend/src/main/java/com/strayanimal/dto/SendMessageDTO.java`
- Create: `backend/src/main/java/com/strayanimal/dto/ResetPasswordDTO.java`
- Create: `backend/src/main/java/com/strayanimal/dto/CreateAdminDTO.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/admin/AdminMessageController.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/admin/AdminUserController.java`

**Interfaces:**
- Produces: `SendMessageDTO{title, content, userIds: List<Long>, all: boolean}`（字段名与现 Map 键一致）

- [ ] **Step 1: 注册查重手机号 + 重置密码多行安全**

`register` 在 username 查重后增加：

```java
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            Long phoneCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getPhone, request.getPhone()));
            if (phoneCount != null && phoneCount > 0) {
                throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该手机号已注册");
            }
        }
```

`resetPasswordByPhone` 改为：

```java
        List<User> users = list(new LambdaQueryWrapper<User>()
                .eq(User::getPhone, phone));
        if (users == null || users.isEmpty()) {
            throw new BusinessException("该手机号未注册");
        }
        if (users.size() > 1) {
            log.error("手机号对应多个账号: phone={}, count={}", phone, users.size());
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该手机号存在异常，请联系管理员");
        }
        User user = users.get(0);
        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
        userAuthCache.evict(user.getId());
        log.info("用户通过手机号重置密码: userId={}, phone={}", user.getId(), phone);
```

- [ ] **Step 2: 唯一索引脚本**

创建 `sql/add-phone-unique.sql`：

```sql
-- 手机号唯一索引（先清理历史重复数据再执行）
-- 保留每个 phone 最小 id，其余置空或人工合并
UPDATE user u
JOIN (
  SELECT phone, MIN(id) AS keep_id
  FROM user
  WHERE phone IS NOT NULL AND phone <> ''
  GROUP BY phone
  HAVING COUNT(*) > 1
) d ON u.phone = d.phone AND u.id <> d.keep_id
SET u.phone = CONCAT('dup_', u.id);

ALTER TABLE user ADD UNIQUE KEY uk_user_phone (phone);
```

- [ ] **Step 3: 消息批量发送 DTO（P1-3）**

创建 `dto/SendMessageDTO.java`：

```java
package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class SendMessageDTO {
    @NotBlank(message = "标题不能为空")
    @Size(max = 100)
    private String title;

    @NotBlank(message = "内容不能为空")
    @Size(max = 2000)
    private String content;

    /** 定向用户 id 列表；与 all 二选一 */
    private List<Long> userIds;

    /** true 表示全量推送 */
    private Boolean all;
}
```

`AdminMessageController` 发送接口改为 `@Valid @RequestBody SendMessageDTO dto`，`all=true` 走全量，否则 `messageService.sendBatchMessage(dto.getUserIds(), ...)`。

- [ ] **Step 4: 管理员创建/重置密码 DTO（P2-7 子集）**

`CreateAdminDTO`：

```java
package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateAdminDTO {
    @NotBlank @Size(min = 3, max = 50)
    private String username;
    @NotBlank @Size(min = 6, max = 20)
    private String password;
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
    private String email;
    private String role;
}
```

`ResetPasswordDTO`：

```java
package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordDTO {
    @NotBlank
    private String username;
    @NotBlank @Size(min = 6, max = 20, message = "密码长度 6-20")
    private String newPassword;
}
```

Controller 字段名与原 Map 的 key 保持一致（`username`/`newPassword`/`phone` 等），前端 body 不改。

- [ ] **Step 5: 编译 + Commit**

Run: `cd backend && mvn -q compile` → SUCCESS

```bash
git add backend sql/add-phone-unique.sql
git commit -m "fix(user): unique phone on register, safe password reset, typed message DTO"
```

---

### Task 6: 业务状态条件更新与常量收敛（P2-2, P2-4, P2-2 附）

**Covers:** S4.7, S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/common/constant/AdoptionApplyStatus.java`
- Modify: `backend/src/main/java/com/strayanimal/service/impl/AdoptionApplyServiceImpl.java`
- Modify: `backend/src/main/java/com/strayanimal/service/impl/RescueReportServiceImpl.java`

**Interfaces:**
- Produces: `AdoptionApplyStatus.CANCELLED = "已撤回"`；状态流转均为条件更新，失败抛 `BIZ_CONFLICT`

- [ ] **Step 1: 增加 CANCELLED 常量**

`AdoptionApplyStatus.java` 增加：

```java
    /** 已撤回（用户主动撤回，终态） */
    public static final String CANCELLED = "已撤回";
```

`cancelApply` 中 `apply.setStatus("已撤回")` → `apply.setStatus(AdoptionApplyStatus.CANCELLED)`。

- [ ] **Step 2: 审核条件更新**

`AdoptionApplyServiceImpl.review` 中 `updateById(apply)` 前改为条件更新：

```java
        boolean updated = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING)
                .set(AdoptionApply::getStatus, status)
                .set(AdoptionApply::getReviewComment, comment)
                .set(AdoptionApply::getReviewerId, SecurityUtil.getCurrentUserId())
                .set(AdoptionApply::getReviewTime, LocalDateTime.now()));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该申请已被处理，请刷新后重试");
        }
```

（`import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;`；`markAdoptedIfPending` 保持。）

`cancelApply`、`signAgreement` 同样改为 `update ... eq(id).eq(status, 原状态)`，失败抛冲突。

`batchReview` 循环内对每条同样条件更新，失败 `failedCount++` 并 continue。

- [ ] **Step 3: 救助接单/结案条件更新**

`RescueReportServiceImpl.handle`（接单）改为：

```java
        boolean updated = update(new LambdaUpdateWrapper<RescueReport>()
                .eq(RescueReport::getId, id)
                .in(RescueReport::getStatus, "待处理", "处理中")  // 以现有状态常量为准
                .set(RescueReport::getStatus, "处理中")
                .set(RescueReport::getHandlerId, SecurityUtil.getCurrentUserId()));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该救助已被接单或状态不允许");
        }
```

`resolve`/结案路径：条件 `eq(id).ne(status, 已结案)` 或按状态机 `in(允许的前驱状态)`。具体状态字面量以 `RescueReportServiceImpl` 现有值为准，替换 `updateById` 全量写。

- [ ] **Step 4: 编译 + Commit**

Run: `cd backend && mvn -q compile` → SUCCESS

```bash
git add backend
git commit -m "fix(biz): conditional status transitions to prevent concurrent overwrite"
```

---

### Task 7: 错误码 / 缓存 / Druid（P2-5, P2-8, P2-9）

**Covers:** S4.8, S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/common/constant/ErrorCode.java`
- Modify: `backend/src/main/java/com/strayanimal/exception/FileException.java`（或 GlobalExceptionHandler 对 FileException 的映射）
- Modify: `backend/src/main/java/com/strayanimal/config/SecurityConfig.java`（AuthenticationEntryPoint / AccessDeniedHandler）
- Modify: `backend/src/main/java/com/strayanimal/service/impl/AnimalServiceImpl.java`（缓存 key）
- Modify: `backend/src/main/resources/application-dev.yml`

**Interfaces:**
- Produces: `ErrorCode.FILE_ERROR(4002)`；Security 鉴权失败返回 `Result.fail` JSON

- [ ] **Step 1: FileException 独立错误码 4002**

`ErrorCode` 增加：

```java
    /** 文件上传/读取错误 */
    FILE_ERROR(4002, "文件处理失败");
```

`GlobalExceptionHandler` 中 FileException 分支 code 由 4001 改为 `ErrorCode.FILE_ERROR.getCode()`（或 4002 字面量）。

- [ ] **Step 2: Security 统一 401/403 JSON**

`SecurityConfig.filterChain` 增加：

```java
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setStatus(401);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期，请重新登录\",\"data\":null}");
                })
                .accessDeniedHandler((req, res, e) -> {
                    res.setStatus(403);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"code\":403,\"message\":\"无权访问\",\"data\":null}");
                }))
```

（放 `.addFilterBefore` 之前。）

- [ ] **Step 3: 缓存 key 哈希 + 事务后失效**

`buildCacheKey` 对 keyword 等用户输入做截断：

```java
        String kw = query.getKeyword();
        if (kw != null && kw.length() > 32) {
            kw = kw.substring(0, 32);
        }
```

`evictListCache` 改为事务同步（`updateXxx` 方法内）：

```java
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
            new org.springframework.transaction.support.TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictListCacheNow();
                }
            });
```

将原 `evictListCache()` 逻辑改名为 `evictListCacheNow()`；若不在事务内则直接调用 `evictListCacheNow()`。

- [ ] **Step 4: Druid 默认口令去掉（P2-9）**

`application-dev.yml`：

```yaml
      login-username: ${DRUID_MONITOR_USERNAME:}
      login-password: ${DRUID_MONITOR_PASSWORD:}
```

（空则 Druid 监控台登录不可用，或注释说明必须注入。）

- [ ] **Step 5: 编译 + Commit**

Run: `cd backend && mvn -q compile` → SUCCESS

```bash
git add backend
git commit -m "fix: unify error codes, secure cache keys, and drop default Druid password"
```

---

### Task 8: 后端规范收尾（P3-1, P3-2, P3-4, P3-5）

**Covers:** S1

**Files:**
- Modify: `backend/src/main/java/com/strayanimal/common/OperationLogAspect.java`
- Modify: `backend/src/main/java/com/strayanimal/controller/admin/AdminAdoptionController.java`
- Modify: `backend/Dockerfile` 或 `Dockerfile.runtime`
- Modify: `backend/pom.xml`

**Steps:**

- [ ] **Step 1: 操作日志补记失败**（`@Around` 或补 `@AfterThrowing`，detail 标注「失败」+ 异常信息）
- [ ] **Step 2: 领养 keyword 要么接入查询要么删除参数**——**最小改动：删除未使用 keyword 参数并同步前端传参可忽略；或 Service 真正 like(applicantName/phone)**。选择：Service 增加 `like(AdoptionApply::getApplicantName, keyword).or().like(AdoptionApply::getPhone, keyword)`。
- [ ] **Step 3: Dockerfile 运行用户**

```dockerfile
RUN addgroup -S app && adduser -S app -G app
USER app
```

（Dockerfile.runtime 同步。）
- [ ] **Step 4: pom 移除未使用 Redisson**（`redisson-spring-boot-starter` 依赖删除，确认无 import）
- [ ] **Step 5: `mvn -q compile` + Commit**

```bash
git commit -m "chore: operation log failures, adoption keyword, non-root image, drop redisson"
```

---
### Task 9: admin XSS + pagination (P0-3, P1-12, P3-8)

Covers: S1, S4.5

Files: frontend-admin rescues/animals/users/adoptions/news/banner/login-log index.vue; delete components/Pagination.vue

- [ ] Step 1: add escapeHtml to rescues/index.vue; wrap row.location, descSummary, row.status in openMarkerInfo template; marker colors only from statusColorMap presets
- [ ] Step 2: fix 7 pagination blocks to v-model:current-page and v-model:page-size plus handleSizeChange
- [ ] Step 3: delete Pagination.vue
- [ ] Step 4: cd frontend-admin && npm run build
- [ ] Step 5: commit fix(admin): escape map info window HTML and fix pagination v-model

---

### Task 10: admin upload/echo/echarts/double-toast (P2-12, P2-15, P2-18, P2-14)

- [ ] Step 1: before-upload jpg/png/webp and 2MB; uploadAction uses VITE_API_BASE_URL
- [ ] Step 2: openDialog init file-list from imageUrls; handleUploadRemove updates form.imageUrls
- [ ] Step 3: dashboard ECharts dispose onBeforeUnmount
- [ ] Step 4: remove duplicate ElMessage.error in page catches
- [ ] Step 5: build + commit

---

### Task 11: router base + 401 + token key + redirect (P0-4, P1-11, P2-20, P3-10)

- [ ] Step 1: createWebHistory(import.meta.env.BASE_URL) on h5/pc/admin; admin routes drop hardcoded /admin prefix; guard uses meta.requiresAdmin
- [ ] Step 2: 401 redirect (BASE_URL or /) + login
- [ ] Step 3: TOKEN_KEY per app stray_animal_token_h5|pc|admin|portal; PC cache clear whitelist
- [ ] Step 4: login redirect must start with / and not //
- [ ] Step 5: build three apps + commit

---

### Task 12: sanitize + agreement + login field (P1-9, P1-10, P2-21)

- [ ] Step 1: h5/pc sanitize.js strip control chars before dangerous protocol check; force rel=noopener noreferrer on target=_blank; keep both files identical
- [ ] Step 2: agreement/index.vue use sanitizeHtml(content)
- [ ] Step 3: admin store accepts userInfo or user
- [ ] Step 4: build + commit

---

### Task 13: h5 only (P1-13, P2-16, P2-17, P2-19)

- [ ] Step 1: confirmFilter no manual refresh; onLoad loadSeq discard stale responses
- [ ] Step 2: list error state retryable
- [ ] Step 3: thumb uses assetUrl
- [ ] Step 4: clear cache deletes stray_animal_* keys; remove hardcoded 12.5 MB
- [ ] Step 5: build + commit

---

### Task 14: portal token / ports / console / upload url (P1-14, P2-13, P3-6, P3-9)

- [ ] Step 1: mountPortalToken only in DEV
- [ ] Step 2: VITE_API_BASE_URL=/api and vite proxy 8080 on four apps
- [ ] Step 3: upload success uses res.data.url or res.data
- [ ] Step 4: esbuild drop console/debugger in production
- [ ] Step 5: four apps build + commit

---

### Task 15: full verification (S5)

- [ ] Step 1: mvn clean compile and mvn test
- [ ] Step 2: four npm run build
- [ ] Step 3: manual checklist login/401, disabled account old token, admin paging, map XSS, animal status edit, config whitelist, agreement API, H5 deep link, rich text strip
- [ ] Step 4: mark report resolved + commit

## Self-Review

- Spec S1 to T1-14; S4.1 T1; S4.2 T2; S4.3 T4; S4.4 T11; S4.5 T3/T9; S4.6 T12; S4.7 T6; S4.8 T5/T7; S5 T15
- No TBD; names match Task 1-8

