---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: 4361715635c960b3c6048de858f72d2c_158c8c50c46a11f19063525400393706
    ReservedCode1: pKHZVHiCOzV3nF04S1mewQXUCYrTbUWui8YWb8iJxblswz52joCoBsRlDC37p1OT2+UzC6pVxHHaGjBsV239XqU4M00PXVInecD/NjI8V18RZpLbbe6OwVRlvZJcy/ik8F0Ei1lcEr1akw9IeAUv0PqhG+jSUdN+no4obFaCuO+vMxUYxT5arACuC7A=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: 4361715635c960b3c6048de858f72d2c_158c8c50c46a11f19063525400393706
    ReservedCode2: pKHZVHiCOzV3nF04S1mewQXUCYrTbUWui8YWb8iJxblswz52joCoBsRlDC37p1OT2+UzC6pVxHHaGjBsV239XqU4M00PXVInecD/NjI8V18RZpLbbe6OwVRlvZJcy/ik8F0Ei1lcEr1akw9IeAUv0PqhG+jSUdN+no4obFaCuO+vMxUYxT5arACuC7A=
---

# CLAUDE.md

## 工作规则

1. **交流语言：** 所有对话使用中文。
2. **优先检查 Skills：** 在执行任何任务之前，先检查 `.claude/skills/` 目录中是否有适配的 skill 可用。
3. **遵循 CLAUDE.md：** 本文件是项目的核心规范文件，包含完整的技术栈、项目结构、常用命令、环境约定、端口映射、已知坑与访问地址，必须严格遵循。
4. **默认模式：** 任何内容简单清晰获取问题和需求，对于用户说明不清晰的直接提出而不是猜测。
5. **按需激活技能：** 只在处理特定文件（如 xlsx/docx/pptx）或用户明确需要时才调用对应 skill/package，不主动预加载。
6. **大文件先定位再读取：** 遇到大文件先确认相关段落再读取，不全文加载。
7. **不清晰就问：** 遇到歧义、多种可能的实现方式、或需求不明确时，直接向用户提问。

---

## 项目概览

基于 **SpringBoot 3 + Vue 3** 的流浪动物救助领养平台（毕业设计 / Web 应用系统课程项目），前后端完全分离的**四端**架构，所有者 Elwood：

| 端 | 目录 | 定位 |
|----|------|------|
| 门户端 | `frontend-portal/` | 展示门户（对外宣传/入口） |
| H5 移动用户端 | `frontend-h5/` | C 端移动端 Web，浏览待领养动物、提交领养申请、发布救助信息、查看申请进度、个人中心 |
| PC 用户端 | `frontend-pc/` | C 端桌面 Web，动物检索、领养申请全流程、救助上报、资讯浏览 |
| PC 管理后台 | `frontend-admin/` | B 端桌面 Web，动物管理、领养审核、救助处理、用户管理、数据看板、操作日志 |

后端为四端提供统一 RESTful API（`backend/`，包名 `com.strayanimal`），前端通过 Axios 调用后端接口，完全解耦。

---

## 技术栈

| 层级 | 技术 | 版本/说明 |
|------|------|-----------|
| 后端语言 | Java | 17 |
| 后端框架 | SpringBoot | **3.2.5**（spring-boot-starter-parent），纯 RESTful API |
| ORM | MyBatis-Plus | **3.5.7**（mybatis-plus-spring-boot3-starter） |
| 数据库 | MySQL | 8.0 容器（库 `stray_animal`），宿主映射 3307 |
| 连接池 | Druid | **1.2.20**（druid-spring-boot-3-starter） |
| 缓存 | Redis | redis:7-alpine，宿主映射 6380；Spring Data Redis + Redisson **3.27.2** + commons-pool2 |
| 安全 | Spring Security + JWT | jjwt **0.12.6**，无状态认证，BCrypt 密码 |
| API 文档 | Knife4j | **4.5.0**（knife4j-openapi3-jakarta-spring-boot-starter），`/doc.html` |
| 文件 | commons-io | 2.15.1；本地磁盘存储，`/uploads/` 前缀 |
| 短信 | 阿里云号码认证-短信认证 | **dypnsapi20170525:2.0.0**（tea-openapi 0.3.12），见「已知坑」 |
| 构建 | Maven | 3.9.11（自定义 `backend/maven-settings.xml`）；前端 npm |
| 容器化 | Docker + Docker Compose | backend + nginx + mysql + redis 四服务编排 |
| 反向代理 | Nginx | nginx:alpine，动静分离 + 反代（见端口映射） |

### 前端技术栈

| 终端 | 框架 | UI 组件库 | 构建 | 状态 | 路由 | HTTP | 包管理器 |
|------|------|-----------|------|------|------|------|----------|
| portal | Vue 3 | —（展示端） | Vite | Pinia | Vue Router 4 | Axios | npm |
| h5 | Vue 3 | Vant（按需引入） | Vite（postcss-px-to-viewport，基准 375px） | Pinia | Vue Router 4 | Axios | npm |
| pc | Vue 3 | Element Plus | Vite | Pinia | Vue Router 4 | Axios | npm |
| admin | Vue 3 | Element Plus + ECharts | Vite（路由懒加载） | Pinia | Vue Router 4 | Axios | npm |

---

## 常用命令

### Docker Compose（项目根 `D:\BYXM`）

```bash
# 启动全栈（mysql + redis + backend + nginx）
docker compose up -d

# 查看状态 / 日志
docker compose ps
docker compose logs -f stray_nginx
docker compose logs -f stray_backend

# 停止（保留卷与容器）/ 彻底停止并移除容器
docker compose down
docker compose down --rmi local

# 仅重启 nginx（当前 nginx 处于 Exited，先 start 或重建）
docker start stray_nginx
docker compose up -d --force-recreate nginx

# ⚠️ nginx 端口对齐：旧容器绑定 8081->80，与 compose 声明 80:80 不一致，
#    需重建容器才能对齐（docker compose up -d --force-recreate nginx 或
#    docker rm -f stray_nginx 后重新 up）
```

### 后端镜像构建（compose 注释指定）

```bash
# 使用本地预构建镜像 byxm-backend:latest
docker build -f backend/Dockerfile.runtime -t byxm-backend:latest ./backend
```

后端根目录存在 `Dockerfile`（多阶段/本地变体）与 `Dockerfile.runtime`（运行时镜像），构建以 **Dockerfile.runtime** 为准。

### 后端本地构建

```bash
cd backend
mvn clean package -DskipTests    # 产物 target/stray-animal-platform-1.0.0.jar
mvn compile                      # 仅编译
```

### 前端四端

```bash
cd frontend-portal | frontend-h5 | frontend-pc | frontend-admin
npm install
npm run dev      # 开发（端口见映射表）
npm run build    # 生产 dist，nginx 挂载 ./frontend-*/dist
```

---

## 环境约定

1. **`.env` 才是 compose 实际加载的文件**（compose 中 `${DB_USERNAME}`、`${JWT_SECRET}`、`${ALIYUN_SMS_*}` 等均从根目录 `.env` 取值）；**`.env.example` 仅是模板**，改动模板不影响运行。
2. **宿主 shell 环境变量优先级高于 `.env`**：compose 变量解析顺序为「宿主 shell 环境变量 > `.env` > compose 内默认值」，部署排查时注意宿主上残留变量会覆盖 `.env` 真实值。
3. `.env` 已在 `.gitignore` 中忽略，**严禁提交**含真实密钥的 `.env` 到版本库。
4. 后端 `application*.yml` 全部使用 `${VAR}` 占位，不硬编码密钥/密码/连接串；compose 中 backend 注入 `SPRING_PROFILES_ACTIVE=prod`（本地默认 dev）。
5. `.env` 变量名清单（**只列变量名，值严禁外泄/硬编码**）：
   - `DB_USERNAME` / `DB_PASSWORD`
   - `JWT_SECRET`（缺失或不足 32 字节时后端拒绝启动）
   - `ALIYUN_SMS_ACCESS_KEY_ID` / `ALIYUN_SMS_ACCESS_KEY_SECRET`
   - `ALIYUN_SMS_SIGN_NAME` / `ALIYUN_SMS_TEMPLATE_CODE` / `ALIYUN_SMS_ENDPOINT`（默认 `dypnsapi.aliyuncs.com`）
   - `ALIYUN_SMS_SCHEME_NAME` / `ALIYUN_SMS_CODE_LENGTH`（默认 6）/ `ALIYUN_SMS_VALID_TIME`（默认 300）
   - （`.env.example` 另含模板：`FILE_UPLOAD_PATH`、`CORS_ALLOWED_ORIGINS`、`DRUID_MONITOR_USERNAME`/`DRUID_MONITOR_PASSWORD`，仅 dev 生效）
6. **部署盘点四步法**：①递归搜全 `docker-compose*.yml` / `nginx*.conf` / `Dockerfile*` / `frp*.toml` / `.env` / `application-*.yml`（注意本地变体如 `docker-compose-localdb.yml`、`Dockerfile.runtime` 及工具目录内的 frp 配置）；②逐一读取；③按「关键内容摘要 + 是否需重写/冗余」列清单；④交叉比对 env 引用关系与 frp client/server 拓扑。
7. **部署就绪核查**须交叉验证：Nginx 路由 vs 后端 URL 前缀（如 `/uploads`）、SSL 真实证书且 `server_name` 改域名、宿主机 80/443/3306 端口占用、`dist`/`jar` 产物时间戳须晚于源码、`.env` 须在部署机创建。

---

## 端口映射表

### Docker 容器（实测 2026-10-10）

| 服务 | 容器名 | 容器内端口 | 宿主映射 | 说明 |
|------|--------|-----------|----------|------|
| MySQL | stray_mysql | 3306 | **3307** | 本机已有 MySQL 占用 3306；后端容器内经 `mysql:3306` 访问 |
| Redis | stray_redis | 6379 | **6380** | `redis-server --appendonly yes` |
| 后端 | stray_backend | 8080 | **无宿主映射** | 仅容器网络内访问，经 nginx 反代 |
| Nginx | stray_nginx | 80 | **实测 8081**（compose 声明 `80:80`） | ⚠️ 旧容器配置为 8081->80，与 compose 不一致，**需重建才对齐**；当前容器 **Exited(127) 处于停止状态**，需 `docker start stray_nginx` |

### 本地开发端口（vite.config.js 实测）

| 端 | 端口 | 地址 |
|----|------|------|
| frontend-h5 | **5173** | http://localhost:5173 |
| frontend-pc | **5174** | http://localhost:5174 |
| frontend-admin | **5175** | http://localhost:5175 |
| frontend-portal | **5176** | http://localhost:5176 |
| 后端 API | **8080** | http://localhost:8080（文档 /doc.html） |

> 四端 dev 端口与 CORS 白名单一致（`cors.allowed-origins` 默认 5173/5174/5175/5176 + `https://example.com`，可用 `CORS_ALLOWED_ORIGINS` 覆盖）。

---

## 已知坑

### 1. 阿里云短信已改造为 dypnsapi（严禁回退旧实现）
- 原实现为 `dysmsapi` `SendSms`（验证码由后端生成、Redis 存明文），**已废弃**。
- 现实现：`dypnsapi20170525` `SendSmsVerifyCode` / `CheckSmsVerifyCode`，**验证码由阿里云动态生成，Redis 不存明文**。
- pom：`dysmsapi20170525:4.6.0 → dypnsapi20170525:2.0.0`（tea-openapi 0.3.12 保留）。
- `SmsService.sendVerificationCodeSms(phone)` **无 code 入参**；新增 `verifySmsCode` 调 `checkSmsVerifyCode`，成功判据 `Code==OK && model.verifyResult=="true"`。
- `VerificationCodeService` 仅保留 `sms:cooldown:`（60s）键，删除了 `sms:code:` / `sms:fail:`。
- `SmsProperties` 新增 `schemeName` / `codeLength=6L` / `validTime=300L`，endpoint 默认 `dypnsapi.aliyuncs.com`。
- `.env` 与 `docker-compose.yml` backend.environment 均已同步注入 `ALIYUN_SMS_*` 变量（见环境约定）。

### 2. nginx 端口不一致 + 停止状态
- 旧 `stray_nginx` 容器绑定 `8081->80`，与 compose 声明 `80:80` 不符；需重建容器对齐（`docker compose up -d --force-recreate nginx`）。
- 当前 nginx Exited(127)，HTTP 探活 `localhost/` 与 `localhost:8081/` 均失败，需先 `docker start stray_nginx`。
- 退出前 8081 曾响应：`/`→301、`/h5/` `/admin/` `/portal/`→200、`/api/`→403（后端未就绪/鉴权）、`/doc.html`→404。

### 3. 端到端路径拼接缺陷
- 曾出现 `/api/api` 双前缀：前端 `VITE_API_BASE_URL=/api` 与后端路由前缀 `/api` 拼接导致；修复后四端统一以 `/api` 为基准，改动后须回归验证登录/列表接口。

### 4. 本机端口占用
- 本机 MySQL 已占用 3306，故容器宿主映射用 3307；后端容器内仍走 `mysql:3306`，不受影响。

### 5. frp 配置（Ubuntu + docker 部署）
- `frpc.toml` 中 `serverAddr=127.0.0.1` 实为**本机自连 frps 的测试配置**，非真实公网穿透；盘点时须确认是否指向真实公网 frps。
- `host.docker.internal` / 本地端口冲突注释 / 本机自签名证书均属 Windows 本地残留，Ubuntu 全容器场景可删。

### 6. 其他
- 部署核查不可只读编排文件就判断就绪（见环境约定第 7 条）。
- 本仓库为毕业设计，优先保证**功能完整可用**，不过度工程化。

---

## 访问地址速查

### Docker 部署（nginx 实测 8081，启动后访问）

| 入口 | 地址 |
|------|------|
| PC 用户端 | http://localhost:8081/ |
| H5 移动端 | http://localhost:8081/h5/ |
| 管理后台 | http://localhost:8081/admin/ |
| 门户端 | http://localhost:8081/portal/ |
| API | http://localhost:8081/api/ |
| 接口文档 | http://localhost:8081/doc.html |

### 本地开发

| 入口 | 地址 |
|------|------|
| H5 / PC / Admin / Portal | http://localhost:5173 / 5174 / 5175 / 5176 |
| 后端 API | http://localhost:8080 |
| 接口文档 | http://localhost:8080/doc.html |

---

## 项目结构

```
D:\BYXM\
├── backend/                            # SpringBoot 后端（com.strayanimal）
│   ├── src/main/java/com/strayanimal/
│   │   ├── common/                     # 统一响应 Result<T>、全局异常、工具类
│   │   ├── config/                     # Security、CORS、文件上传、MyBatis-Plus、Redis
│   │   ├── controller/admin|user/      # 管理端 /api/admin/**，用户端 /api/**
│   │   ├── entity/ dto/ mapper/ service/impl/  security/  exception/
│   │   ├── src/main/resources/         # application.yml + application-{dev,prod}.yml
│   │   ├── Dockerfile / Dockerfile.runtime / maven-settings.xml / pom.xml
│   ├── frontend-portal|h5|pc|admin/    # 四端前端（Vite + Vue3 + Pinia）
│   ├── sql/                            # init.sql（建库建表）、seed.sql（测试数据）
│   ├── docs/                           # er-diagram.md、api-reference.md、deploy-guide.md
│   ├── ssl/                            # 证书（本地自签名，生产需替换）
│   ├── docker-compose.yml / nginx.conf / .env / .env.example / CLAUDE.md
```

---

## 代码规范（摘要）

- **统一响应：** 所有接口返回 `Result<T>`（code/message/data），成功 `Result.ok(data)`，失败 `Result.fail(code, message)`。
- **全局异常：** `@RestControllerAdvice` 集中捕获，禁止 Controller 层 try-catch 包裹业务逻辑。
- **参数校验：** DTO 用 Jakarta Validation（`@NotBlank`/`@NotNull`/`@Size`/`@Pattern`）。
- **分页：** MyBatis-Plus `Page<T>` + `PageQuery` DTO，响应 `{ total, page, size, records }`。
- **权限：** `@RequireRole` + JWT 拦截器，角色 `USER`/`ADMIN`/`SUPER_ADMIN`；管理端接口类级别 `@RequireRole(ADMIN)`。
- **文件上传：** 仅 `jpg/jpeg/png/webp`，单张 ≤5MB、单次 ≤20MB，返回 `/uploads/` URL。
- **密码：** BCrypt 加密，禁止明文存储/日志输出。
- **事务：** 多表写操作 `@Transactional(rollbackFor = Exception.class)`。
- **实体：** Lombok `@Data`、`@TableId(IdType.AUTO)`、`@TableField(fill=...)` + `MetaObjectHandler`、`@TableLogic`。
- **前端：** 统一 Axios 实例（`@/api/request.js`，请求拦截注入 Bearer token，401 跳登录）；token 存 `localStorage`（`utils/auth.js`）；路由守卫 `beforeEach`；异步页面覆盖 loading/empty/error/success 四态；`VITE_API_BASE_URL` 走 `.env`，禁止硬编码 URL。
- **H5 专属：** postcss-px-to-viewport（基准 375px）、Vant 按需引入、图片懒加载、触底加载（单页 ≤10 条）。
- **通用约束：** 禁止硬编码密钥/密码/API 地址；严禁字符串拼接 SQL；`.env`/`node_modules`/`target`/`*.log`/`upload/`/`.idea` 不提交。

---

## 数据库设计（核心表）

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `animal` | 动物信息 | id, name, species, breed, age, gender, size, health_status, vaccinated, sterilized, description, image_urls(TEXT 逗号分隔), status(待领养/已领养), shelter_location, is_deleted |
| `adoption_apply` | 领养申请 | id, animal_id, user_id, applicant_name, phone, email, address, housing_type, has_experience, reason, status(待审核/审核通过/已拒绝/已签署协议), review_comment, reviewer_id |
| `rescue_report` | 救助上报 | id, user_id, location, description, images, animal_count, status(待处理/处理中/已救助/已结案/无法处理), handler_id, follow_notes |
| `user` | 用户 | id, username, password(BCrypt), phone, email, avatar_url, role, status(正常/禁用) |
| `log` | 操作日志 | id, user_id, username, action, target_type, target_id, detail, ip_address, create_time |

- 主键 `BIGINT AUTO_INCREMENT`；时间字段 `datetime`，`create_time`/`update_time` 自动填充；逻辑删除 `is_deleted`（0 正常 / 1 删除）；枚举以字符串存储 + `@EnumValue` 映射；索引：`animal.status`、`adoption_apply.animal_id/user_id`、`user.username`（唯一）。

---

## 接口设计规范

- RESTful：`GET /api/animals`（page/size/status/species/keyword）、`GET /api/animals/{id}`、`POST /api/animals`、`PUT /api/animals/{id}`、`DELETE /api/animals/{id}`（逻辑删除）、`PATCH /api/animals/{id}/status`、`POST /api/admin/adoption/{id}/review`。
- 路径：管理端 `/api/admin/**`（需 ADMIN）；用户端 `/api/**`；公开 `/api/public/**`（无需认证）；认证 `/api/auth/login|register|refresh`。
- 响应：分页 `{ code:200, message, data:{ total, page, size, records } }`；业务错误 `{ code:4001, message, data:null }`；认证错误 `{ code:401, ... }`。

---

## 业务流程与状态约束

```
动物：待领养 ──(领养审核通过)──▶ 已领养（已领养不可再申请）
领养申请：待审核 ──▶ 审核通过 ──▶ 已签署协议；└─▶ 已拒绝（终态，review_comment 必填）
救助：待处理 ──▶ 处理中 ──▶ 已救助 ──▶ 已结案；└─▶ 无法处理（终态，follow_notes 说明）
用户：正常 ←──▶ 禁用
```

- 领养审核**必须**管理员手动操作，禁止自动通过；审核/删除/禁启用/状态变更必须写 `log` 表。

---

## Skills 库

项目 `.claude/skills/` 预装 26 个 skills，执行任务前优先检查适配 skill。项目专用 5 个：`springboot-backend-reference`、`vue-frontend-reference`、`h5-mobile-reference`、`pc-desktop-reference`、`devops-deploy-reference`；另有 21 个通用 skills（academic-paper、deep-research、docx、pdf、pptx、xlsx、frontend-design、webapp-testing 等）。
*（内容由AI生成，仅供参考）*
