# 全量缺陷修复 · 设计文档

- **日期**：2026-08-16
- **依据**：`docs/compose/reports/2026-08-16-code-audit.md`（45 条）
- **约束**：API 契约兼容；最小改动；不过度工程化（CLAUDE.md）

## [S1] 目标

清零审查报告中 45 条问题（P0–P3），恢复安全与生产可用性，不改变对外接口契约。

## [S2] 非目标

- 不做 packages/shared 完整抽取（仅去重需同步修复的 sanitize 等）
- 不改数据库表结构（除非唯一索引类修复所需，且提供 sql 脚本）
- 不重构业务流程/状态机语义，仅补防护与常量收敛

## [S3] 执行策略

按模块聚类，减少同一文件重复打开：

| 批次 | 范围 | 内容 |
|------|------|------|
| B1 | 后端安全/核心 | P0-1 配置泄露、P0-2 JWT 回库、P1-4 XFF、P1-5 分页上限、P1-6 越权、P1-7 文档、P1-8 短信限流、P2-6 CORS、P2-11 SecureRandom |
| B2 | 后端业务/健壮性 | P1-1 status 覆盖、P1-2 手机号唯一、P1-3 消息 CCE、P2-1 公开查询、P2-2 并发条件更新、P2-3 状态校验、P2-4 已撤回常量、P2-5 错误码、P2-7 Map→DTO、P2-8 缓存、P2-9 Druid、P2-10 SQL 日志 |
| B3 | 后端规范 | P3-1..P3-5 |
| B4 | admin 前端 | P0-3 地图 XSS、P1-12 分页、P2-12 上传、P2-15 ECharts、P2-18 图片回显、P2-14 双弹窗、P3-8 Pagination 接入 |
| B5 | h5/pc 共用 | P1-9 sanitize、P1-10 协议页、P1-11 401 跳转、P0-4 路由 base、P2-14 双弹窗、P2-17 assetUrl、P2-20 token key、P2-21 登录字段、P3-10 redirect |
| B6 | h5 专属 | P1-13 筛选竞态、P2-16 列表错误态、P2-19 清除缓存 |
| B7 | portal/杂项 | P1-14 token URL、P2-13 端口、P3-6 console、P3-7 sanitize 去重、P3-9 request 统一 |

## [S4] 关键设计决策

### [S4.1] 配置公开面（P0-1）
`SystemConfigService.getAllConfigMap()` 保持签名兼容；新增 `getPublicConfigMap()` 按 key 白名单过滤（站点名、联系方式、协议文案、功能开关等展示类）。`/api/config/all` 改调公开方法。管理端 upsert 增加 key 白名单校验（拒绝任意 key）。

### [S4.2] JWT 回库校验（P0-2）
`JwtAuthenticationFilter` 解析 claims 后按 userId 查用户（`UserService` + Redis 短 TTL 缓存，禁用/改密/改角色时失效）。校验 `status==正常` 并用**库中 role** 覆盖 claims role。`refresh` 同样回库，并将旧 jti 加入黑名单（令牌轮换）。

### [S4.3] 动物编辑 status（P1-1）
`updateAnimal` 改为显式字段赋值（或 copy 后恢复 status 原值）；`updateStatus`/`batchUpdateStatus` 白名单校验 `AnimalStatus`。

### [S4.4] 路由 base（P0-4）
三端统一 `createWebHistory(import.meta.env.BASE_URL)`；admin 路由 path 去掉手写 `/admin` 前缀（与 base 对齐）；401 跳转改为 `BASE_URL + 'login'`。

### [S4.5] 分页
- 后端：`PageQuery` 加 `@Min(1) @Max(100)`，MyBatis-Plus `maxLimit(500)`（导出路径不受影响，导出用独立 batch size）
- 前端 admin：7 处 `v-model:page/size` 改 `v-model:current-page/page-size`，或接入 `components/Pagination.vue`

### [S4.6] sanitize 去重（P3-7 子集）
h5/pc 的 `utils/sanitize.js` 修复漏洞后，抽到可共享位置（如各自保留 wrapper、核心逻辑同步；或 monorepo 外直接复制同内容并加注释同步约定）。**最小改动方案**：修漏洞时两份同改同内容，不做包抽取。

### [S4.7] 并发防护（P2-2）
状态流转改为条件更新（`update ... where status=原状态`），影响行数 0 则抛冲突。不引入乐观锁版本列（避免改表）。

### [S4.8] API 兼容性红线
- 不改 URL、请求/响应字段名、分页结构 `{total,page,size,records}`
- 新增 DTO 只替代裸 `Map` 入参的**请求体字段名保持一致**
- 错误码：修复撞码时**保留** `BIZ_CONFLICT=4001`，FileException 改为独立码段（如 4002/4101），并同步前端对码的处理（若仅展示 message 则无需改）

## [S5] 验证

| 层 | 手段 |
|----|------|
| 后端 | `mvn compile`（或 `mvn test` 现有 FileServiceImplTest）；重点手测：登录/禁用/refresh、动物编辑 status、分页 size、配置接口、批量消息 |
| admin | 翻页、地图视图 XSS 用例、上传、编辑动物图片 |
| h5/pc | `/h5/` 与根路径深链接、sanitize 恶意 HTML 用例、401 跳转、筛选列表 |
| 回归 | 登录、动物列表/详情、领养申请、救助上报主流程 |

## [S6] 风险

| 风险 | 缓解 |
|------|------|
| JWT 回库增加延迟 | Redis 缓存用户状态 30–60s；失败时拒绝（fail-closed） |
| 路由 base 改动影响 dev | dev 下 BASE_URL=`/` 行为不变；build 后用 nginx 子路径验证 |
| 配置白名单遗漏导致前端缺项 | 先盘点前端实际读取的 config key，白名单并集 |
| 错误码改动影响前端 | 前端以 message 展示为主，不依赖具体 code 分支则安全 |
