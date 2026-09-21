---
name: springboot-backend-reference
description: SpringBoot 3.x 后端开发参考手册。覆盖 MyBatis-Plus CRUD/分页/逻辑删除/自动填充、Spring Security + JWT 无状态认证/BCrypt/方法级权限控制、Redisson Redis 缓存/JWT 黑名单/验证码存储、Knife4j API 文档自动生成、Spring PetClinic 官方最佳实践。Make sure to use this skill whenever the user writes or modifies any SpringBoot backend code — including entity, mapper, service, controller, security config, Redis cache, file upload, exception handling, or API documentation. Also trigger on mentions of MyBatis-Plus, Spring Security, JWT, BCrypt, Redis, Redisson, Knife4j, Swagger, OpenAPI, or any `/api/**` endpoint implementation.
---

# SpringBoot 后端开发参考手册

基于 CLAUDE.md 技术栈（SpringBoot 3.x + Java 17 + MyBatis-Plus 3.x + MySQL 8.0 + Redis 7.x + Spring Security + JWT + Knife4j），整合以下 5 个官方仓库的核心知识。

---

## 一、仓库与用途

| 仓库 | 用途 | 本项目匹配点 |
|------|------|-------------|
| [baomidou/mybatis-plus](https://github.com/baomidou/mybatis-plus) | MyBatis-Plus 官方仓库 | `@TableLogic` 逻辑删除、`MetaObjectHandler` 自动填充 `create_time`/`update_time`、`Page<T>` 分页、`@EnumValue` 枚举映射 |
| [spring-projects/spring-security](https://github.com/spring-projects/spring-security) | Spring Security 官方仓库 | `SecurityFilterChain` 配置、`PasswordEncoder`(BCrypt)、`@PreAuthorize` 方法级权限、JWT 无状态会话 |
| [spring-projects/spring-petclinic](https://github.com/spring-projects/spring-petclinic) | SpringBoot 官方宠物诊所示例 | 宠物实体 CRUD 最佳实践、分层架构、RESTful API 设计、Spring 官方代码风格 |
| [redisson/redisson](https://github.com/redisson/redisson) | Redisson Redis 客户端 | SpringBoot 集成 Redis 缓存、JWT 黑名单（令牌失效）、验证码 TTL 存储 |
| [xiaoymin/knife4j](https://github.com/xiaoymin/knife4j) | Knife4j (Swagger 增强) | SpringBoot 3.x 集成配置、`@Operation`/`@Tag` 注解、OpenAPI 3.0 规范 |

---

## 二、关键代码模式

### 2.1 MyBatis-Plus 实体类模板

```java
@Data
@TableName("animal")
public class Animal {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    // 枚举字段，使用 @EnumValue 标记数据库存储值
    private AnimalSpecies species;  // 猫/狗/其他

    // 自动填充：INSERT 时填充
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    // 自动填充：INSERT 和 UPDATE 时填充
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // 逻辑删除：0=正常，1=已删除
    @TableLogic
    private Integer isDeleted;
}
```

### 2.2 MetaObjectHandler 自动填充

```java
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }
}
```

### 2.3 枚举映射（@EnumValue）

```java
public enum AnimalStatus {
    AVAILABLE("待领养"),
    ADOPTED("已领养");

    @EnumValue  // 存入数据库的值
    private final String value;

    @JsonValue  // 序列化到前端的值
    public String getValue() { return value; }
}
```

### 2.4 分页查询

```java
// Controller
@GetMapping("/api/animals")
public Result<PageResult<AnimalVO>> list(AnimalPageQuery query) {
    Page<Animal> page = new Page<>(query.getPage(), query.getSize());
    Page<AnimalVO> result = animalService.queryPage(page, query);
    return Result.ok(PageResult.of(result));
}

// Service
public Page<AnimalVO> queryPage(Page<Animal> page, AnimalPageQuery query) {
    LambdaQueryWrapper<Animal> wrapper = new LambdaQueryWrapper<Animal>()
        .eq(StringUtils.hasText(query.getStatus()), Animal::getStatus, query.getStatus())
        .eq(query.getSpecies() != null, Animal::getSpecies, query.getSpecies())
        .like(StringUtils.hasText(query.getKeyword()), Animal::getName, query.getKeyword());
    return animalMapper.selectPage(page, wrapper).convert(AnimalVO::from);
}
```

### 2.5 Spring Security + JWT 配置

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/public/**", "/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**").hasRole("USER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

### 2.6 JWT 工具类核心方法

```java
public class JwtUtil {
    // 生成 token，有效期 24 小时
    public String generateToken(Long userId, String username, String role) { ... }

    // 解析 token，返回 Claims
    public Claims parseToken(String token) { ... }

    // 验证 token 是否有效且未过期
    public boolean validateToken(String token) { ... }

    // 从 token 中提取用户 ID
    public Long getUserIdFromToken(String token) { ... }
}
```

### 2.7 自定义权限注解

```java
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    RoleEnum[] value();  // RoleEnum: USER, ADMIN, SUPER_ADMIN
}

// 切面校验
@Aspect
@Component
public class RequireRoleAspect {
    @Around("@annotation(requireRole)")
    public Object checkRole(ProceedingJoinPoint pjp, RequireRole requireRole) throws Throwable {
        // 从 SecurityContext 获取当前用户角色，与 requireRole.value() 比对
    }
}
```

### 2.8 Redisson Redis 缓存配置

```java
@Configuration
public class RedisConfig {
    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer().setAddress("redis://localhost:6379");
        return Redisson.create(config);
    }
}

// 验证码存储（5 分钟 TTL）
public void saveVerifyCode(String phone, String code) {
    RBucket<String> bucket = redissonClient.getBucket("verify_code:" + phone);
    bucket.set(code, 5, TimeUnit.MINUTES);
}

// JWT 黑名单（用户登出后使 token 失效）
public void addToBlacklist(String token, long expirationMillis) {
    RBucket<String> bucket = redissonClient.getBucket("blacklist:" + token);
    bucket.set("1", expirationMillis, TimeUnit.MILLISECONDS);
}
```

### 2.9 Knife4j 配置（SpringBoot 3.x）

```java
@Configuration
public class Knife4jConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("流浪动物救助领养平台 API")
                .version("1.0")
                .description("SpringBoot 3.x + Vue 3 流浪动物救助领养平台接口文档"));
    }
}
```

### 2.10 统一响应 Result<T>

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {
    private int code;
    private String message;
    private T data;

    public static <T> Result<T> ok(T data)       { return new Result<>(200, "success", data); }
    public static <T> Result<T> fail(int code, String msg) { return new Result<>(code, msg, null); }
}

// 分页响应结构
@Data
public class PageResult<T> {
    private long total;
    private int page;
    private int size;
    private List<T> records;

    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(page.getTotal(), (int) page.getCurrent(), (int) page.getSize(), page.getRecords());
    }
}
```

### 2.11 全局异常处理

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    // 业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    // 参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage).collect(Collectors.joining(", "));
        return Result.fail(400, msg);
    }

    // 认证异常
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException e) {
        return Result.fail(401, "权限不足");
    }
}
```

### 2.12 文件上传规范

```java
@PostMapping("/upload")
public Result<String> upload(@RequestParam("file") MultipartFile file) {
    // 格式校验
    String ext = FilenameUtils.getExtension(file.getOriginalFilename());
    if (!List.of("jpg", "jpeg", "png", "webp").contains(ext.toLowerCase())) {
        throw new BusinessException(4001, "仅支持 jpg/jpeg/png/webp 格式");
    }
    // 大小校验（单文件 ≤ 5MB）
    if (file.getSize() > 5 * 1024 * 1024) {
        throw new BusinessException(4002, "单张图片不能超过 5MB");
    }
    // 存储并返回 URL
    String url = fileService.store(file);
    return Result.ok(url);
}
```

---

## 三、事务与日志规范

### 事务

```java
@Service
public class AdoptionApplyServiceImpl extends ServiceImpl<AdoptionApplyMapper, AdoptionApply>
    implements AdoptionApplyService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, ReviewRequest request) {
        // 1. 更新申请状态
        // 2. 若审核通过，同步更新动物状态为"已领养"
        // 3. 写入操作日志
    }
}
```

### 操作日志切面

```java
@Aspect
@Component
public class OperationLogAspect {
    @AfterReturning("@annotation(com.strayanimal.common.annotation.LogOperation)")
    public void logOperation(JoinPoint joinPoint) {
        // 获取操作人、操作类型、目标对象、详情，写入 log 表
    }
}

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogOperation {
    String action();      // 审核领养/删除动物/禁启用用户/处理救助/发布资讯
    String targetType();  // 对应的表名
}
```

---

## 四、使用时机

| 开发场景 | 参考章节 |
|---------|---------|
| 新建实体类 | 2.1 MyBatis-Plus 实体类模板 |
| 配置自动填充 | 2.2 MetaObjectHandler |
| 枚举类型映射 | 2.3 枚举映射 |
| 分页列表接口 | 2.4 分页查询 |
| 认证授权配置 | 2.5 Spring Security + JWT |
| JWT 生成/解析 | 2.6 JWT 工具类 |
| 自定义权限校验 | 2.7 自定义权限注解 |
| Redis 缓存/验证码/黑名单 | 2.8 Redisson 配置 |
| API 文档生成 | 2.9 Knife4j |
| 接口响应封装 | 2.10 统一响应 Result<T> |
| 异常处理 | 2.11 全局异常处理 |
| 文件上传 | 2.12 文件上传规范 |
| 多表操作 | 3.1 事务 |
| 操作审计 | 3.2 操作日志切面 |