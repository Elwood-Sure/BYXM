# CLAUDE.md

## 工作规则

1. **交流语言：** 所有对话使用中文。
2. **优先检查 Skills：** 在执行任何任务之前，先检查 `.claude/skills/` 目录中是否有适配的 skill 可用。
3. **遵循 CLAUDE.md：** 本文件是项目的核心规范文件，包含完整的技术栈、项目结构、代码规范、数据库设计、接口规范与开发顺序，必须严格遵循。
4. **默认模式：**任何内容简单清晰获取问题和需求，对于用户说明不清晰的直接提出而不是猜测。
5. **按需激活技能：** 只在处理特定文件（如 xlsx/docx/pptx）或用户明确需要时才调用对应 skill/package，不主动预加载。
6. **代码输出精简：**
7. **大文件先定位再读取：** 遇到大文件先确认相关段落再读取，不全文加载。
8.  **不清晰就问：** 遇到歧义、多种可能的实现方式、或需求不明确时，直接向用户提问。



---

## 项目概述

基于 **SpringBoot + Vue 3** 的流浪动物救助领养平台，采用前后端完全分离的三端架构：

- **H5 移动用户端（C 端）：** 响应式移动端 Web 应用，适配主流手机浏览器。功能涵盖浏览待领养动物、在线提交领养申请、发布流浪动物救助信息、查看申请进度、个人中心等。
- **PC 用户端（C 端）：** 桌面端 Web 应用，面向领养者提供更丰富的浏览与操作体验。功能涵盖动物信息检索、领养申请全流程、救助上报、资讯浏览等。
- **PC 管理后台（B 端）：** 桌面端 Web 应用，面向救助站工作人员。功能涵盖动物信息管理、领养申请审核、救助信息处理、用户管理、数据统计看板与操作日志审计。

后端为三端提供统一的 RESTful API 服务，三套前端各自独立部署，通过 Axios 统一调用后端接口，实现前后端完全解耦。

**本仓库为毕业设计 / Web 应用系统课程项目。**

---

## 技术栈

| 层级 | 技术 | 版本/说明 |
|------|------|-----------|
| 后端语言 | Java | 17 |
| 后端框架 | SpringBoot | 3.x，纯 RESTful API 模式 |
| ORM | MyBatis-Plus | 3.x，简化 CRUD 与分页 |
| 数据库 | MySQL | 8.0，InnoDB 引擎，主配置数据持久化 |
| 缓存 | Redis | 7.x，验证码存储、热点数据缓存、JWT 令牌失效管理 |
| 安全框架 | Spring Security + JWT | 无状态认证，BCrypt 密码加密，角色权限控制 |
| API 文档 | Knife4j | Swagger 增强版本，自动生成接口文档 |
| 文件存储 | 本地磁盘 | 开发环境文件上传，生产环境可迁移至对象存储 |
| 构建工具 | Maven | 依赖管理与项目构建 |
| 容器化 | Docker + Docker Compose | 后端、前端、MySQL、Redis 容器编排，一键部署 |
| 反向代理 | Nginx | HTTPS 证书管理、静态资源直接响应、API 反向代理与动静分离 |
| 开发工具 | IntelliJ IDEA + VS Code | 后端与前端 IDE |


### 前端技术栈

| 终端 | 框架 | UI 组件库 | 构建工具 | 状态管理 | 路由 | HTTP 客户端 | 包管理器 |
|------|------|-----------|----------|----------|------|-------------|----------|
| H5 移动用户端 | Vue 3 | Vant UI | Vite | Pinia | Vue Router 4 | Axios | npm |
| PC 用户端 | Vue 3 | Element Plus | Vite | Pinia | Vue Router 4 | Axios | npm |
| PC 管理后台 | Vue 3 | Element Plus | Vite | Pinia | Vue Router 4 | Axios | npm |

---

## 项目结构

```
stray-animal-platform/
├── backend/                            # SpringBoot 后端工程
│   ├── src/main/java/com/strayanimal/
│   │   ├── common/                     # 通用类（全局异常处理、统一响应封装、工具类）
│   │   ├── config/                     # 配置类（Security、CORS、文件上传、MyBatis-Plus、Redis）
│   │   ├── controller/
│   │   │   ├── admin/                  # 管理端接口（/api/admin/**）
│   │   │   └── user/                   # 用户端接口（/api/**）
│   │   ├── entity/                     # 实体类（对应数据库表，含逻辑删除、自动填充注解）
│   │   ├── dto/                        # 数据传输对象（请求 Request、响应 Response、分页查询 PageQuery）
│   │   ├── mapper/                     # MyBatis-Plus Mapper 接口
│   │   ├── service/                    # 业务接口
│   │   │   └── impl/                   # 业务实现类
│   │   ├── security/                   # JWT 过滤器、Spring Security 配置、权限注解、认证工具类
│   │   └── exception/                  # 自定义异常类（业务异常、认证异常、文件异常）
│   ├── src/main/resources/
│   │   ├── application.yml             # 主配置文件（数据库、Redis、文件路径、JWT 密钥）
│   │   ├── application-dev.yml         # 开发环境配置
│   │   └── mapper/                     # MyBatis XML（复杂查询与联表查询时使用）
│   ├── pom.xml                         # Maven 依赖管理
│   ├── Dockerfile                      # 后端 Docker 镜像构建文件
│   └── .gitignore
│
├── frontend-h5/                        # H5 移动用户端（Vue 3 + Vant UI）
│   ├── src/
│   │   ├── api/                        # Axios 封装实例 + 按功能模块拆分的接口定义
│   │   ├── assets/                     # 图片资源、全局样式（含移动端适配样式）
│   │   ├── components/                 # 公共组件（动物卡片、图片轮播、空状态、加载态、错误态）
│   │   ├── router/                     # 路由配置 + 导航守卫（token 判断 + 未登录跳转）
│   │   ├── stores/                     # Pinia 状态管理（用户状态、动物列表缓存）
│   │   ├── views/                      # 页面视图（首页、动物列表、动物详情、登录注册、领养申请、个人中心、救助上报）
│   │   ├── utils/                      # 工具函数（token 管理、日期格式化、表单校验、图片压缩）
│   │   ├── App.vue                     # 根组件（含全局 keep-alive 配置）
│   │   └── main.js                     # 入口文件（注册 Vant UI 按需引入组件）
│   ├── vite.config.js                  # Vite 配置（postcss-px-to-viewport 移动端适配）
│   ├── .env.development                # 开发环境变量（VITE_API_BASE_URL）
│   ├── .env.production                 # 生产环境变量
│   ├── package.json
│   └── .gitignore
│
├── frontend-pc/                        # PC 用户端（Vue 3 + Element Plus）
│   ├── src/
│   │   ├── api/                        # Axios 封装实例 + 接口定义（与 H5 端共享同一套 API）
│   │   ├── assets/                     # 图片资源、全局样式
│   │   ├── components/                 # 公共组件（动物卡片、筛选面板、图片预览、状态标签）
│   │   ├── router/                     # 路由配置 + 导航守卫
│   │   ├── stores/                     # Pinia 状态管理
│   │   ├── views/                      # 页面视图（首页、动物列表与筛选、动物详情、领养申请、个人中心、救助上报、资讯浏览）
│   │   ├── utils/                      # 工具函数
│   │   ├── App.vue
│   │   └── main.js                     # 入口文件（全量引入 Element Plus）
│   ├── vite.config.js
│   ├── .env.development
│   ├── .env.production
│   ├── package.json
│   └── .gitignore
│
├── frontend-admin/                     # PC 管理后台（Vue 3 + Element Plus）
│   ├── src/
│   │   ├── api/                        # Axios 封装实例 + 管理端接口定义
│   │   ├── assets/                     # 图片资源、全局样式
│   │   ├── components/                 # 公共组件（数据表格、图表卡片、操作确认弹窗、状态流转组件）
│   │   ├── router/                     # 路由配置（懒加载 + 按功能模块分组）+ 权限守卫
│   │   ├── stores/                     # Pinia 状态管理（管理员状态、数据刷新标记）
│   │   ├── views/                      # 页面视图（数据看板、动物管理、领养审核、救助管理、用户管理、操作日志、资讯发布）
│   │   ├── utils/                      # 工具函数
│   │   ├── App.vue
│   │   └── main.js                     # 入口文件（全量引入 Element Plus + ECharts）
│   ├── vite.config.js
│   ├── .env.development
│   ├── .env.production
│   ├── package.json
│   └── .gitignore
│
├── docs/                               # 文档
│   ├── er-diagram.md                   # 数据库 ER 图
│   ├── api-reference.md                # API 接口说明文档
│   └── deploy-guide.md                 # Docker Compose 部署说明
│
├── sql/                                # 数据库脚本
│   ├── init.sql                        # 建库建表 + 初始化数据（管理员账号、状态枚举值）
│   └── seed.sql                        # 测试数据填充脚本
│
├── docker-compose.yml                  # 容器编排配置（backend + nginx + mysql + redis）
├── nginx.conf                          # Nginx 总配置文件（动静分离、HTTPS、反代、gzip）
└── README.md                           # 项目说明（启动步骤、环境要求、技术架构图）
```

---

## 代码规范

### Java 后端

- **统一响应：** 所有接口返回 `Result<T>`，包含 `code`（状态码）、`message`（提示信息）、`data`（业务数据）。成功调用 `Result.ok(data)`，业务失败调用 `Result.fail(code, message)`。
- **全局异常：** 使用 `@RestControllerAdvice` 集中捕获异常，覆盖业务异常 `BusinessException`、参数校验异常 `MethodArgumentNotValidException`、认证异常 `AccessDeniedException`，禁止在 Controller 层使用 try-catch 包裹业务逻辑。
- **参数校验：** Controller 层入参 DTO 使用 Jakarta Validation 注解（`@NotBlank`、`@NotNull`、`@Size`、`@Pattern` 等），拒绝空值或非法格式数据进入 Service 层。
- **分页：** 统一使用 MyBatis-Plus `Page<T>`，分页请求参数封装为 `PageQuery` DTO（含 `page`、`size`、`sortField`、`sortOrder` 字段），响应结构固定为 `{ total, page, size, records: [...] }`。
- **权限控制：** 自定义 `@RequireRole` 注解配合 JWT 拦截器实现方法级角色校验。角色枚举包含 `USER`（普通用户）、`ADMIN`（管理员）、`SUPER_ADMIN`（超级管理员）。管理端接口类级别标注 `@RequireRole(ADMIN)`。
- **文件上传：** 仅允许 `jpg`、`jpeg`、`png`、`webp` 四种图片格式，单张文件不超过 5MB，单次请求不超过 20MB。上传后返回文件访问 URL，统一存储至配置的 `file.upload.path` 目录。
- **日志：** 关键操作（领养申请审核、动物信息删除、用户状态变更、救助信息处理）写入 `log` 表，记录操作人、操作类型、目标对象、操作详情与时间戳。
- **密码：** 用户密码使用 BCrypt 加密存储，不可逆。登录时使用 Spring Security `PasswordEncoder` 进行密文比对，禁止明文存储或日志打印密码。
- **事务：** Service 层涉及多表写操作的方法标注 `@Transactional(rollbackFor = Exception.class)`，确保数据一致性。
- **实体类规范：** 所有实体类使用 Lombok `@Data` 简化代码；主键使用 `@TableId(type = IdType.AUTO)`；时间字段使用 `@TableField(fill = FieldFill.INSERT)` 和 `@TableField(fill = FieldFill.INSERT_UPDATE)` 配合 `MetaObjectHandler` 自动填充；逻辑删除字段使用 `@TableLogic`。

### Vue 前端（三端通用）

- **组件命名：** 单文件组件文件名使用 PascalCase（如 `AnimalCard.vue`、`AdoptionForm.vue`）。页面视图文件可使用 kebab-case（如 `animal-detail.vue`）以区分页面与组件。
- **API 调用：** 统一走 `@/api/request.js` 导出的 Axios 实例，配置 `baseURL`、请求拦截器（自动注入 `Authorization: Bearer <token>`）、响应拦截器（统一错误提示，401 自动跳转登录页）。
- **Token 管理：** 登录成功后 JWT token 存储于 `localStorage`，`utils/auth.js` 提供统一的 `getToken()`、`setToken()`、`removeToken()` 方法。请求拦截器自动从 `localStorage` 读取 token 注入请求头。
- **路由守卫：** `router.beforeEach` 判断 token 是否存在，未登录用户仅能访问首页、登录页、注册页、动物详情页（只读），其他页面自动重定向至登录页。
- **管理端路由：** 所有管理端页面路由配置为懒加载（`() => import(...)`），按功能模块分组（动物管理、领养审核、救助管理、用户管理、系统日志），减少首屏体积。
- **环境变量：** 前端 API 基础地址统一走 `.env` 文件的 `VITE_API_BASE_URL`，禁止在代码中硬编码 URL。开发环境指向 `http://localhost:8080`，生产环境指向 Nginx 代理地址。
- **错误状态覆盖：** 每个涉及异步数据加载的页面需覆盖四种状态：loading（加载中骨架屏或 Spin）、empty（空数据提示与引导操作）、error（错误提示与重试按钮）、success（正常渲染），禁止页面白屏或静默失败。

### H5 移动用户端特有规范

- **响应式适配：** 使用 `postcss-px-to-viewport` 插件将 px 单位自动转换为 vw 单位，设计稿基准宽度 375px。禁止使用固定 px 宽度超出屏幕可视区域。
- **触摸交互：** 列表项支持滑动删除操作（Vant `SwipeCell`）；长列表使用 Vant `List` 组件实现滚动触底加载；图片预览使用 Vant `ImagePreview`；表单输入使用移动端友好的数字键盘（`type="tel"`、`type="digit"`）。
- **性能：** 动物列表页图片使用懒加载（Vant `Lazyload` 指令），列表分页加载单页不超过 10 条。
- **Vant UI 引入：** 使用按需引入方式（`unplugin-vue-components` 自动按需导入），仅引入实际使用的组件，控制打包体积。

### 通用约束

- 禁止硬编码密钥、密码、API 地址、数据库连接信息，一律走配置文件（`application.yml` 或 `.env`）或环境变量。
- 禁止提交 `.env`（含 `.env.development`、`.env.production`，模板文件 `.env.example` 除外）、`node_modules/`、`target/`、`*.log`、`upload/`、`.idea/`，`.gitignore` 必须在项目初始化阶段配置完整。
- 跨域：开发环境下后端配置 `CorsFilter` 允许前端开发服务器来源（`http://localhost:5173`、`http://localhost:5174`、`http://localhost:5175`）；生产环境通过 Nginx 同域反代消除跨域。
- 数据库敏感配置（用户名、密码）在 `application.yml` 中使用 `${DB_USERNAME}`、`${DB_PASSWORD}` 环境变量占位，实际值由 Docker Compose 的 `environment` 注入或系统环境变量提供。
- JWT 密钥 (`jwt.secret`) 至少 256 位随机字符串，通过环境变量注入，禁止在配置文件中明文书写。

---

## 数据库设计

### 核心表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `animal` | 动物信息 | id, name, species(猫/狗/其他), breed, age, gender(公/母/未知), size(小型/中型/大型), health_status, vaccinated(是/否), sterilized(是/否), description, image_urls(TEXT,逗号分隔URL), status(待领养/已领养), shelter_location, create_time, update_time, is_deleted |
| `adoption_apply` | 领养申请 | id, animal_id, user_id, applicant_name, phone, email, address, housing_type(自有/租赁/宿舍), has_experience(是/否), reason(TEXT), status(待审核/审核通过/已拒绝/已签署协议), review_comment, reviewer_id, create_time, review_time, update_time |
| `rescue_report` | 救助上报 | id, user_id, location, description(TEXT), images(TEXT,逗号分隔URL), animal_count, status(待处理/处理中/已救助/已结案/无法处理), handler_id, follow_notes(TEXT), create_time, resolve_time, update_time, is_deleted |
| `user` | 用户 | id, username, password(BCrypt加密), phone, email, avatar_url, role(USER/ADMIN/SUPER_ADMIN), status(正常/禁用), last_login_time, create_time, update_time, is_deleted |
| `log` | 操作日志 | id, user_id, username, action(枚举:审核领养/删除动物/禁启用用户/处理救助/发布资讯), target_type, target_id, detail(TEXT), ip_address, create_time |

### 设计规范

- 主键统一使用 `BIGINT AUTO_INCREMENT`。
- 时间字段命名规范：创建时间 `create_time`、更新时间 `update_time`、审核时间 `review_time`、解决时间 `resolve_time`，类型统一为 `datetime`。
- MyBatis-Plus `MetaObjectHandler` 自动填充 `create_time`（INSERT 时填充）与 `update_time`（INSERT 和 UPDATE 时填充），实体类中通过 `@TableField(fill = ...)` 声明。
- 逻辑删除标记字段 `is_deleted`（`0` = 正常，`1` = 已删除），实体类标注 `@TableLogic`，MyBatis-Plus 自动在查询和删除操作中拼接 `is_deleted = 0` 条件。
- 动物图片 URL 使用逗号分隔字符串存储于 `image_urls` 字段（`TEXT` 类型），返回前端时解析为数组。
- 枚举类型字段（如 `species`、`status`、`role`）在数据库中以字符串形式存储，应用层使用 Java `enum` 进行类型安全映射，MyBatis-Plus 通过 `@EnumValue` 注解自动转换。
- 索引建立：`animal.status` 加普通索引（列表频繁按状态筛选），`adoption_apply.animal_id` 加普通索引，`adoption_apply.user_id` 加普通索引，`user.username` 加唯一索引。

---

## 接口设计规范

### RESTful 风格

- 列表查询：`GET /api/animals`，支持 Query String 参数（`page`、`size`、`status`、`species`、`keyword`）。
- 详情查询：`GET /api/animals/{id}`。
- 新增：`POST /api/animals`，请求体 JSON。
- 编辑：`PUT /api/animals/{id}`，请求体 JSON（仅发送变更字段）。
- 删除：`DELETE /api/animals/{id}`（逻辑删除，is_deleted 置 1）。
- 状态变更：`PATCH /api/animals/{id}/status`，请求体 `{ "status": "已领养" }`。
- 审核操作：`POST /api/admin/adoption/{id}/review`，请求体 `{ "status": "审核通过", "comment": "..." }`。

### 路径规范

- 管理端接口统一 `/api/admin/**` 前缀，需管理员角色令牌。
- 用户端接口（H5 与 PC 用户端共用）统一 `/api/**` 前缀，需普通用户角色令牌。
- 公开接口（动物列表、动物详情、资讯列表）走 `/api/public/**` 前缀，无需认证。
- 认证接口：`/api/auth/login`（登录）、`/api/auth/register`（注册）、`/api/auth/refresh`（令牌刷新）。

### 响应规范

- 列表接口返回分页结构：`{ "code": 200, "message": "success", "data": { "total": 100, "page": 1, "size": 10, "records": [...] } }`。
- 单条数据返回：`{ "code": 200, "message": "success", "data": { ... } }`。
- 操作成功返回：`{ "code": 200, "message": "操作成功", "data": null }`。
- 业务错误返回：`{ "code": 4001, "message": "该动物已被领养，无法重复申请", "data": null }`。
- 认证错误返回：`{ "code": 401, "message": "token已过期，请重新登录", "data": null }`。

---

## 开发顺序

```
第一阶段：核心基础设施与动物 CRUD（第 1-2 周）
  后端：
    - 初始化 SpringBoot 工程，配置 pom.xml 依赖
    - 配置 application.yml（数据库、Redis、JWT 密钥）
    - 实现统一响应 Result<T>、全局异常处理 @RestControllerAdvice
    - 实现 MyBatis-Plus 自动填充 MetaObjectHandler
    - 实现 JWT 工具类、Spring Security 配置、登录注册接口、token 刷新接口
    - 完成 animal 实体、Mapper、Service、Controller（CRUD + 分页列表 + 公开列表接口）
    - 完成 user 实体、Mapper、Service、Controller（注册、登录、个人信息编辑）
    - 配置 CorsFilter、Knife4j API 文档
  H5 移动用户端 + PC 用户端：
    - 初始化 Vue 3 + Vite 工程，配置 Vant UI / Element Plus
    - 封装 Axios 实例 + 登录 token 管理
    - 实现首页、动物列表（分页 + 筛选）、动物详情
    - 实现登录注册页面、路由守卫
  PC 管理后台：
    - 初始化工程，配置 Element Plus
    - 实现管理端登录、动物管理列表（CRUD + 图片上传）

第二阶段：核心业务流程（第 3-4 周）
  后端：
    - 完成 adoption_apply 实体、Mapper、Service、Controller（申请、列表、审核）
    - 完成 rescue_report 实体、Mapper、Service、Controller（上报、处理、结案）
    - 实现 @RequireRole 权限注解与角色校验
    - 实现文件上传接口（本地磁盘存储、格式与大小校验）
    - 实现日志记录切面（关键操作自动写 log 表）
  H5 移动用户端 + PC 用户端：
    - 实现领养申请全流程（填写表单、提交申请、查看进度列表与详情）
    - 实现救助上报（定位 + 图片上传 + 表单提交）
    - 实现个人中心（个人信息编辑、申请记录、救助记录、收藏）
  PC 管理后台：
    - 实现领养审核页面（列表、详情查看、审核操作、审核意见填写）
    - 实现救助管理页面（列表、分配处理、状态流转、结案记录）

第三阶段：完善收尾与部署（第 5-6 周）
  后端：
    - 实现数据统计接口（动物数量趋势、领养率、救助完成率、用户增长）
    - Redis 缓存集成（动物列表热点数据缓存、验证码存储、JWT 黑名单）
    - 性能优化（分页查询索引优化、N+1 查询问题消除）
    - 编写 Dockerfile、docker-compose.yml、nginx.conf
  H5 移动用户端：
    - 移动端适配校验（多种屏幕尺寸测试）
    - 图片懒加载、列表触底加载、骨架屏
    - 状态覆盖补全（loading/empty/error/success）
  PC 用户端：
    - UI 优化、交互动效完善
    - 状态覆盖补全
  PC 管理后台：
    - 实现数据统计看板（ECharts 图表：动物趋势折线图、领养率饼图、用户增长柱状图）
    - 操作日志页面
    - 批量操作功能（批量删除、批量导出）
  DevOps：
    - Docker Compose 全栈联调（backend + h5 + pc + admin + mysql + redis + nginx）
    - 编写部署文档
    - 撰写毕业论文初稿
```

---

## 业务流程与状态约束

### 动物状态流转

```
待领养 ──(领养审核通过)──▶ 已领养
```

- 动物新增时默认为「待领养」状态。
- 管理员审核领养申请通过后，系统自动将对应动物状态变更为「已领养」。
- 「已领养」状态的动物不允许被再次申请领养。

### 领养申请状态流转

```
待审核 ──▶ 审核通过 ──▶ 已签署协议
         └──▶ 已拒绝（终态）
```

- 领养审核必须由管理员手动操作，禁止自动通过。
- 审核拒绝需填写拒绝原因（`review_comment` 必填）。
- 审核操作写入 log 表，记录审核人、时间、结果。

### 救助信息状态流转

```
待处理 ──▶ 处理中 ──▶ 已救助 ──▶ 已结案
                   └──▶ 无法处理（终态）
```

- 管理员接单处理将状态从「待处理」变更为「处理中」。
- 救助完成后变更为「已救助」，后续可结案归档。
- 无法处理的救助需填写 `follow_notes` 说明原因。

### 用户状态

```
正常 ←──▶ 禁用
```

- 管理员可禁用违规用户，禁用后无法登录。
- 禁用/启用操作写入 log 表。

---

## 重要约束

- 领养审核**必须**管理员手动操作，不允许自动通过。
- 用户密码使用 BCrypt 加密存储，禁止明文存储或日志输出。
- 生产环境部署：后端 jar + 三套前端静态资源统一挂在 Nginx 下同域反代，避免跨域问题。
- 核心业务操作（领养审核、动物删除、用户禁用/启用、救助状态变更）必须写入操作日志。
- 优先保证**功能完整可用**，不必过度工程化。
- H5 移动端注重**浏览体验**（加载速度、触摸友好、响应式适配）；PC 用户端注重**信息丰富度**；PC 管理后台注重**操作效率**（批量操作、数据可视化、状态流转直观）。
- 所有涉及图片上传的场景需前端进行预校验（格式、大小），后端再次校验后存储。
- SQL 脚本使用参数化查询（MyBatis-Plus 默认），严禁字符串拼接 SQL，防止注入攻击。

---

## Skills 库

项目已安装 26 个 skills，位于 `.claude/skills/`，执行任务前优先检查是否有适配的 skill。

### 项目专用 Skills（5 个）

| Skill 名称 | 覆盖领域 | 适用场景 |
|-----------|---------|---------|
| **springboot-backend-reference** | SpringBoot 3.x + MyBatis-Plus + Spring Security + Redis + Knife4j | 编写任何后端代码或配置（entity/mapper/service/controller/security/Redis/API 文档） |
| **vue-frontend-reference** | Vue 3 + Vite + Axios + Pinia + Vue Router + unplugin-vue-components | 三端通用：工程初始化、API 封装、路由守卫、状态管理、组件按需导入 |
| **h5-mobile-reference** | H5 移动端专属：Vant UI + postcss-px-to-viewport 适配 | H5 端开发：懒加载、触底加载、滑动删除、图片预览、移动端表单 |
| **pc-desktop-reference** | PC 用户端 + 管理后台专属：Element Plus + ECharts | PC 端开发：数据表格/表单/弹窗/上传/图表看板 |
| **devops-deploy-reference** | Docker Compose + Dockerfile + Nginx | 容器编排、镜像构建、Nginx 动静分离与反向代理、HTTPS 配置 |

### 通用 Skills（21 个）

项目初始预装的 21 个通用 skills（academic-paper、deep-research、docx、pdf、pptx、xlsx、frontend-design、webapp-testing 等），详见 `.claude/skills/` 目录。

---

## 操作日志

工具调用由 `.claude/hooks/loop_detector.py` 自动记录与处理，无需手动干预。日志文件 `.claude/operation_log.jsonl`，超 800 条或 7 天自动清理。