# 流浪动物救助领养平台 · 全面代码审查报告

- **日期**：2026-10-16
- **修复状态**：已在分支 `fix/audit-2026-08-16` 完成 P0 全部 + P1/P2 绝大多数 + P3 大部分（见分支 commit）
- **范围**：`backend/`（Java 源码 + pom/application*.yml）、`frontend-admin/`、`frontend-h5/`、`frontend-pc/`、`frontend-portal/`（src 源码 + vite/env/router 配置）
- **方法**：静态审查 + 交叉核对 CLAUDE.md 代码规范；P0/P1 条目均经人工复核确认
- **合计**：45 条（后端 22 + 前端 23）

### 修复摘要（分支 fix/audit-2026-08-16）

| 状态 | 条目 |
|------|------|
| ✅ 已修 | P0-1..4；P1-1..8、P1-9..14；P2-1、P2-2（领养/救助接单）、P2-3、P2-4、P2-5（FileException 4002）、P2-6、P2-7（消息/管理员 DTO）、P2-8、P2-9、P2-10、P2-11、P2-12（admin 上传）、P2-13、P2-15、P2-16、P2-17、P2-18、P2-19、P2-20、P2-21；P3-2（sortField）、P3-3、P3-4、P3-5、P3-6（esbuild drop）、P3-8（删除死组件）、P3-9、P3-10 |
| ⚠️ 部分 | P2-2 其余状态流转（resolve/batch）、P2-14 双弹窗（约定拦截器提示，页面 catch 未全部清理） |
| ⛔ 未做 | P3-1（OperationLog 已补失败记录，可算已修）、P3-7（sanitize 已同步，未抽 packages/shared，按最小改动决策） |

## 分级说明

| 级别 | 含义 |
|------|------|
| P0 | 阻断 / 安全高危（可被利用或生产不可用） |
| P1 | 功能性 bug / 明确安全缺陷 |
| P2 | 明显缺陷、一致性、体验/健壮性问题 |
| P3 | 可维护性建议、死代码、规范 |

---

# 一、后端 backend

## [P0-1] 公开接口无差别泄露全部系统配置
- 位置：`backend/src/main/java/com/strayanimal/config/SecurityConfig.java:35`、`controller/user/ConfigController.java:25-27`、`service/impl/SystemConfigServiceImpl.java:24-31`、`controller/admin/AdminConfigController.java:38-50`
- 问题：`/api/config/**` 匿名放行，`getAllConfig()` 直接返回全表配置 map，无 public/private 区分。管理端又支持 upsert 任意 key，敏感项一旦写入即被匿名读取。
- 建议：增加 `isPublic` 字段或公开 key 白名单；敏感配置改由环境变量注入，禁止任意 key upsert。

## [P0-2] JWT 只验签不查库：禁用/降权用户令牌持续有效
- 位置：`security/JwtAuthenticationFilter.java:83-94`、`controller/user/AuthController.java:171-184`、`security/JwtUtil.java:35`
- 问题：过滤器仅验签 + 登出黑名单，`userId/role` 全取自 claims，从不回库校验。禁用/降权后旧 token 24h 内仍可用；`/api/auth/refresh` 用旧 claims 续签且旧 token 不作废，等价无限期会话。
- 建议：按 userId 回查用户状态与角色（可 Redis 缓存）；改密/禁用/降权时拉黑该用户全部 jti；refresh 轮换并作废旧 token。

## [P1-1] 编辑动物 BeanUtils 全量复制用 null 覆盖 status
- 位置：`service/impl/AnimalServiceImpl.java:99-110`、`dto/AnimalSaveDTO.java:50`
- 问题：`copyProperties(dto, animal)` 会用 null 覆盖同名属性。前端编辑不传 status → 状态被置 null（动物从列表消失）；传任意值则绕过状态机。
- 建议：更新时显式逐字段赋值，或 copy 后恢复原 status；状态变更只走 `updateStatus` 并校验合法值。

## [P1-2] 手机号注册不查重，忘记密码 getOne 多行抛 500
- 位置：`service/impl/UserServiceImpl.java:79-95, 309-317`、`controller/user/AuthController.java:128-138`
- 问题：注册仅校验 username 唯一；`resetPasswordByPhone` 用 `getOne(phone)`，多行命中抛 TooManyResultsException。
- 建议：注册校验手机号唯一 + DB 唯一索引；重置改 `list()` 明确 0/1/多 分支。

## [P1-3] 批量系统通知 userIds 未受检转型，必现 ClassCastException
- 位置：`controller/admin/AdminMessageController.java:39-43`、`service/impl/MessageServiceImpl.java:123-141`
- 问题：`Map` 入参反序列化为 `List<Integer>`，强转 `(List<Long>)` 后遍历拆箱抛 CCE，定向推送不可用。
- 建议：改 `@Valid` DTO（`List<Long> userIds`），废弃裸 Map。

## [P1-4] 可伪造 X-Forwarded-For 绕过登录失败锁定
- 位置：`controller/user/AuthController.java:190-201`、`common/LoginAttemptService.java:38-40,79-85`
- 问题：无条件信任 XFF 首段，锁定键含 ip，换伪造 XFF 即重置计数，防爆破失效。
- 建议：仅可信反代后启用 XFF（RemoteIpValve / forward-headers-strategy）；锁定键叠加 UA/设备维度。

## [P1-5] 分页 size 无上限，可一页拉全表
- 位置：`config/MybatisPlusConfig.java:18`、`dto/PageQuery.java:8-9` 及各分页接口
- 问题：`size` 无 `@Max`，`PaginationInnerInterceptor` 未设 `maxLimit`，`?size=1000000` 可拉全量。
- 建议：全局 `maxLimit(500)`，`PageQuery` 加 `@Min(1) @Max(100)`。

## [P1-6] ADMIN 可禁用 SUPER_ADMIN（垂直越权）
- 位置：`controller/admin/AdminUserController.java:58-64,99-105`、`service/impl/UserServiceImpl.java:172-183,233-249`
- 问题：禁用/批量禁用不校验目标角色，普通 ADMIN 可禁用全部超管；delete 路径有"保留最后一个超管"防护，禁用路径没有。
- 建议：ADMIN 不得操作 SUPER_ADMIN；禁用也复用"至少保留一个可用超管"。

## [P1-7] 生产开启在线 API 文档且匿名可访问
- 位置：`resources/application-prod.yml:44-51`、`config/SecurityConfig.java:37`
- 问题：prod 显式开启 springdoc/knife4j，`/doc.html`、`/v3/api-docs/**` permitAll。
- 建议：prod 默认关闭；演示用独立 profile；或加 IP 白名单/基本认证。

## [P1-8] 短信验证码接口缺 IP 限流与人机验证
- 位置：`controller/user/AuthController.java:108-119`、`common/VerificationCodeService.java:38-47`
- 问题：匿名可达，仅手机号 60s 冷却，可轮换号码短信轰炸；无图形验证码。
- 建议：叠加 IP 限流 + 日配额；发送前校验图形验证码。

## [P2-1] 公开动物接口未用 queryPublicPage/getPublicDetail（死代码）
- 位置：`controller/user/AnimalController.java:26-35`、`service/impl/AnimalServiceImpl.java:170-182`
- 问题：公开端调 `queryPage`（status 透传可查任意状态），强制 AVAILABLE 的公开方法无调用方。

## [P2-2] 救助/领养流程 check-then-act 并发竞态
- 位置：`RescueReportServiceImpl.java:81-91`、`AdoptionApplyServiceImpl.java:107-135,169-185`
- 问题：读状态→内存判断→`updateById` 全量更新，无乐观锁/条件更新；可重复接单、重复审核互相覆盖。

## [P2-3] 动物状态变更无合法值校验
- 位置：`AnimalServiceImpl.java:114-123,197-206`
- 问题：任意字符串入库；脏状态使 `markAdoptedIfPending` 永远失败。

## [P2-4] 取消申请硬编码"已撤回"
- 位置：`AdoptionApplyServiceImpl.java:181`、`common/constant/AdoptionApplyStatus.java:12-21`
- 问题：未纳入状态常量/状态机，与审核路径割裂。

## [P2-5] 错误码冲突与响应结构不一致
- 位置：`GlobalExceptionHandler.java:44-48`、`ErrorCode.java:32`、`Result.java:16-34`、`JwtAuthenticationFilter.java:126-131`
- 问题：FileException 4001 与 BIZ_CONFLICT 撞码；`Result.ok()` 消息随机；Security 过滤器链鉴权失败不走统一 Result JSON。

## [P2-6] CORS 允许全部请求头 + 凭证，白名单含占位域名
- 位置：`CorsConfig.java:35-38`、`application.yml:85-87`
- 问题：`allowedHeaders("*")` + `allowCredentials(true)`；默认白名单含 `https://example.com`。

## [P2-7] 多处裸 Map 入参绕过 Bean Validation
- 位置：`AdminUserController.java:70-88`、`AdminMessageController.java:39-50`、`AdminConfigController.java:38-49`、`AuthController.java:110-114`

## [P2-8] 动物列表缓存 key 含用户原始 keyword；事务提交前失效缓存
- 位置：`AnimalServiceImpl.java:153-167`、`common/RedisService.java:61-88`
- 问题：随机 keyword 可灌满 Redis；写库与缓存失效存在竞态脏读窗口。

## [P2-9] Druid 监控台默认口令 admin123
- 位置：`application-dev.yml:23-28`

## [P2-10] MyBatis SQL 全量打印到 stdout（含生产）
- 位置：`application.yml:46-50`（prod 未覆盖）

## [P2-11] 图形验证码使用 Math.random()
- 位置：`common/CaptchaService.java:95-101,167-171`
- 建议：改 `SecureRandom`。

## [P3-1] 操作日志切面只记成功操作
- 位置：`common/OperationLogAspect.java:33-64`

## [P3-2] 死字段/死代码：sortField、adoption keyword、gif 分支
- 位置：`dto/PageQuery.java:10-11`、`AdminAdoptionController.java:36-38`、`FileServiceImpl.java:118-121`

## [P3-3] LoginAttemptService 失败计数非原子递增
- 位置：`common/LoginAttemptService.java:47-59`

## [P3-4] Dockerfile 以 root 运行
- 位置：`backend/Dockerfile:18-32`

## [P3-5] pom 引入 Redisson 但代码未使用
- 位置：`pom.xml:73-77`

### 后端已排查未见问题
- SQL 注入：全链路 Lambda 参数绑定，无 `${}`/`.last()/.apply()`
- 文件上传：扩展名白名单 + 魔数 + ImageIO 解码 + UUID 重命名
- 水平越权：消息/收藏/领养/救助用户侧均有 userId 归属校验

---

# 二、前端四端

## [P0-3] 管理端救助地图 InfoWindow 存储型 XSS
- 位置：`frontend-admin/src/views/admin/rescues/index.vue:291-302`（另 273 行 marker content）
- 问题：用户提交的 location/description 直接拼进 HTML 字符串 `infoWindow.setContent`。攻击者提交 `<img onerror=...>` 类描述，管理员打开地图视图即执行脚本，可窃取 localStorage token。
- 建议：HTML 转义或 sanitize；详情按钮改局部节点绑定，勿用全局 `document.getElementById`。

## [P0-4] 三端路由 createWebHistory() 未传 base，子路径部署失配
- 位置：`frontend-h5/src/router/index.js:141`、`frontend-pc/src/router/index.js:111`、`frontend-admin/src/router/index.js:89`（均 `createWebHistory()`）
- 问题：vue-router 默认 base=`/`，不读 `import.meta.env.BASE_URL`。H5 挂 `/h5/` 时深链接全部 NotFound；admin 靠路由 path 手写 `/admin` 前缀侥幸兼容，但 `/login` 路由在 `/admin/` 部署下不可直达（会被 nginx 送到 PC 包）。
- 建议：`createWebHistory(import.meta.env.BASE_URL)`，路由 path 去掉手写前缀；回归验证各子路径深链接刷新。

## [P1-9] sanitize.js 危险协议过滤可被控制字符绕过
- 位置：`frontend-h5/src/utils/sanitize.js:33-38`、`frontend-pc/src/utils/sanitize.js` 同构
- 问题：`href="java&#x0A;script:..."` 解码后 `startsWith('javascript:')` 为 false，危险链接放行；`target=_blank` 未强制 `rel=noopener`。
- 建议：校验前剥离 `[\u0000-\u0020]`；强制 `rel="noopener noreferrer"`；或换 DOMPurify。

## [P1-10] PC 协议页 v-html 未过 sanitizeHtml
- 位置：`frontend-pc/src/views/agreement/index.vue:25`
- 问题：news/message 均 sanitize，唯独协议页裸 v-html，配置污染即对全体 PC 用户 XSS。

## [P1-11] 401 跳转硬编码 `/login`，与子路径部署冲突
- 位置：`frontend-admin/src/api/request.js:41`、`frontend-h5/src/api/request.js:45`、`frontend-pc/src/api/request.js:43`
- 建议：`import.meta.env.BASE_URL + 'login'` 或 router 跳转。

## [P1-12] 管理端 el-pagination 用错 v-model，翻页不刷新
- 位置：`frontend-admin/src/views/admin/{animals,users,adoptions,rescues,news,banner,login-log}/index.vue`（7 处 `v-model:page` / `v-model:size`）
- 问题：Element Plus 仅支持 `v-model:current-page` / `v-model:page-size`；`page` 永远为 1，`size` 误绑组件尺寸。PC 端写法正确可对照。
- 建议：改正确 v-model，或接入已有 `components/Pagination.vue`（当前死代码）。

## [P1-13] H5 动物列表筛选双触发 refresh，竞态列表重复
- 位置：`frontend-h5/src/views/animal/list.vue:167-176`、`components/AnimalListContent.vue:54-115`
- 问题：confirmFilter 手动 refresh + watch 再 refresh，两次 page=1 并发 push → 条目重复；无请求序号丢弃过期响应。

## [P1-14] Token 经 URL query 传入/接受
- 位置：`frontend-portal/src/App.vue:85-89`、各端 `utils/portal-entry.js`
- 问题：`mountPortalToken` 无条件接受任意 `?token=`，可会话覆盖（注入登录）；token 进浏览器历史/日志。
- 建议：改一次性 code 或 postMessage；仅 dev 生效。

## [P2-12] 管理端上传缺 before-upload 校验，action 硬编码
- 位置：`animals/news/banner/settings/RichEditor` 多处 `action="/api/admin/file/upload"`
- 问题：仅 `accept=image/*`，无大小/类型校验；绕过 axios 统一封装。

## [P2-13] dev 代理端口与 API baseURL 不一致（8080 vs 8081）
- 位置：各端 `vite.config.js:25` vs `.env.development`
- 问题：axios 直连 8081，el-upload 走 vite 代理 8080，上传与业务接口必挂一半。

## [P2-14] 错误提示双重弹窗（拦截器 + 页面 catch）
- 位置：各端 `api/request.js` + 页面 catch

## [P2-15] ECharts 实例卸载未 dispose
- 位置：`frontend-admin/src/views/admin/dashboard/index.vue:143-160,202-205`

## [P2-16] H5 列表加载失败被吞（finished=true 无错误态）
- 位置：`frontend-h5/src/views/animal/components/AnimalListContent.vue:84-86`

## [P2-17] H5 部分缩略图未过 assetUrl，dev 裂图
- 位置：`frontend-h5/src/views/home/index.vue:42`、`animal/components/AnimalListContent.vue:15`

## [P2-18] 编辑动物时已有图片不回显、无法删旧图
- 位置：`frontend-admin/src/views/admin/animals/index.vue:196-200,334,356-361`

## [P2-19] H5"清除缓存"假功能，大小硬编码
- 位置：`frontend-h5/src/views/settings/index.vue:39-48`

## [P2-20] 四端共享同一 localStorage token key，跨端会话互覆
- 位置：各端 `utils/auth.js:1`（`stray_animal_token`）
- 问题：同域部署下用户端登录覆盖管理员 token；PC `localStorage.clear()` 误伤他端。

## [P2-21] 登录响应字段假设不一致（userInfo vs user）
- 位置：`frontend-portal/src/App.vue:107`、`frontend-admin/src/stores/user.js:21-26`

## [P3-6] console.error 残留 40+ 处
## [P3-7] h5/pc 大面积重复代码（api/sanitize/assetUrl/stores/登录注册页）
## [P3-8] Pagination 封装组件无引用（死代码）
## [P3-9] request 封装细节不一致（baseURL 兜底、上传返回结构两套口径）
## [P3-10] 登录后 redirect 未校验合法性（开放重定向弱风险）
- 位置：`frontend-h5/src/views/login/index.vue:106-107`、`frontend-pc` 同构

### 前端已排查未见问题
- 定时器/事件清理基本到位（TabBar 轮询、验证码倒计时、地图 geocodeTimer 等）
- Admin 权限判定已改为服务端 userInfo 单一数据源
- 前端 `.env.*` 仅高德 Web key；注意仓库根 `.env` 含阿里云 AK/SK 与 JWT_SECRET 真值（建议单独处理，勿提交）

---

# 三、修复优先级建议

| 批次 | 范围 | 条目 | 预估 |
|------|------|------|------|
| A 安全高危 | P0 全部 + 关键 P1 | P0-1..4、P1-6、P1-9、P1-10、P1-14 | 中 |
| B 生产可用 | 路由 base、分页、上传、端口、状态覆盖 | P0-4、P1-1、P1-3、P1-11、P1-12、P2-12、P2-13、P2-18 | 中 |
| C 健壮性 | 并发、限流、缓存、错误码 | P1-4、P1-5、P1-7、P1-8、P2-2..P2-8、P2-14..P2-21 | 大 |
| D 规范清理 | 死代码、重复代码、日志 | P3 全部 | 小 |
