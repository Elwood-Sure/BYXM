# 问题记录与修复方案（Issue & Fix Log）

本文档记录本项目开发与测试过程中发现并修复的问题，以及当前仍在规划中的改进项。每项包含：现象、根因、解决办法、验证状态。

---

## 一、后端问题

### 1. 种子数据 BCrypt 密文无效（登录 401）
- **现象**：`sql/init.sql` 预置的 admin/testuser 密码明文被当作密文直接入库，`$2a$...` 前的占位未正确转义，登录时报「用户名或密码错误」。
- **根因**：初始 SQL 里的 BCrypt 字符串未使用真实哈希，且 shell 转义把 `$` 吞掉。
- **解决**：重新用 `BCryptPasswordEncoder` 生成真实密文，通过 SQL 文件 + `Get-Content -Raw | mysql` 管道方式写入（避免 cmd/PowerShell 转义破坏 `$`）。
- **验证**：admin / testuser 登录均返回 200。✅

### 2. SecurityConfig 角色匹配不支持 SUPER_ADMIN
- **现象**：SUPER_ADMIN 账号访问 `/api/admin/**` 报 403。
- **根因**：`hasRole("ADMIN")` 只匹配 ADMIN。
- **解决**：改为 `hasAnyRole("ADMIN", "SUPER_ADMIN")`。
- **验证**：admin(SUPER_ADMIN) 访问管理接口 200。✅

### 3. 管理端救助详情接口缺失
- **现象**：`GET /api/admin/rescues/{id}` 返回 code=500（未定义路由，落到静态资源兜底）。
- **根因**：AdminRescueController 只有列表/状态流转接口，无详情接口。
- **解决**：新增 `@GetMapping("/{id}")` 返回 `RescueReport`。
- **验证**：详情返回含 resolveTime 等完整字段。✅

### 4. log 表 target_id 全为 NULL
- **现象**：操作日志记录的 target_id 为空，无法追溯操作对象。
- **根因**：`OperationLogAspect` 从未设置 targetId。
- **解决**：新增 `extractTargetId(MethodSignature, JoinPoint)`，从参数名为 `id` / `userId` 的 Long 参数提取，写入日志并拼进 detail。
- **验证**：审核领养、处理救助、发布资讯产生的日志均带正确 target_id。✅

### 5. refresh 接口匿名 token 缺陷
- **现象**：无登录态请求 `/api/auth/refresh` 会签发 role=ANONYMOUS 的新 token。
- **根因**：公开路径直接放行未解析 token，SecurityUtil 拿不到 userId。
- **解决**：双管齐下——`JwtAuthenticationFilter` 在公开路径也尝试解析有效 token（有效则认证，无效按匿名放行）；`AuthController.refresh()` 校验 `userId == null` 时抛 401。
- **验证**：无 token 401、带有效 token 刷新成功且角色保留、伪造 token 401。✅

### 6. 重复领养申请未拦截
- **现象**：同一用户可对同一动物重复提交「待审核」申请。
- **根因**：apply 接口无查重。
- **解决**：`AdoptionApplyServiceImpl.apply()` 提交前统计该用户对该动物 pending 申请数，>0 抛业务异常 4001「您对该动物已提交过申请，请等待审核结果」。
- **验证**：重复提交被拒绝，其他动物可正常申请。✅

### 7. 管理员访问用户端接口被拒（403）
- **现象**：管理员在 PC 用户端点击「个人中心」提示无权限。
- **根因**：`/api/**` 路径 `hasRole("USER")` 排除 ADMIN/SUPER_ADMIN。
- **解决**：放宽为 `hasAnyRole("USER","ADMIN","SUPER_ADMIN")`，三个用户端控制器 `@RequireRole` 同步放宽。管理员可浏览用户端，但管理操作仍严格限定 `/api/admin/**`。
- **验证**：admin 访问 `/api/user/profile`、`/api/adoption/my` 均 200；普通用户访问 `/api/admin/**` 仍 403。✅

---

## 二、前端问题

### 8. H5 个人中心路由缺失
- **现象**：H5 个人中心仅一个 `/profile` 入口，页面内申请记录/救助记录/编辑资料均为空态。
- **解决**：新增 `/profile/adoptions`、`/profile/rescues`、`/profile/edit` 三条路由（requiresAuth），新建三个 Vant 页面：我的申请（触底加载+状态标签）、我的救助、资料编辑（手机号正则校验）。
- **验证**：build 通过，index chunk 体积增大印证新页已打包。✅

### 9. PC 个人中心未接 API
- **现象**：PC 个人中心的「我的领养申请」「我的救助上报」是写死的空态。
- **解决**：接入 `/api/adoption/my`、`/api/rescue/my`，el-table 渲染 + 状态映射标签 + 刷新按钮 + 空态保留。
- **验证**：build 通过。✅

### 10. 待审核申请无前置提示
- **现象**：用户已提交某动物申请后，详情页/申请页仍可再次操作。
- **解决**：H5 与 PC 两端详情页、申请页查询 pending 申请，存在则禁用按钮并提示「已提交申请，请等待审核」。
- **验证**：双端 build 通过，接口链路正常。✅

### 11. 管理后台无移动端适配
- **现象**：手机 375px 下后台侧边栏占 220px、弹窗 500~650px 溢出、表格固定操作列横向冲突、登录卡片 420px 超屏。
- **解决**：
  - 布局 `App.vue`：<768px 隐藏固定侧边栏，顶栏汉堡按钮打开 `el-drawer` 承载菜单（菜单项抽为 `menuItems` 数组两处复用）；桌面端保留折叠逻辑。
  - 登录卡片改为 `width:90%; max-width:420px`。
  - 各模块 `el-dialog` 固定宽改 `:width="isMobile ? '92%' : 'xxx'"`。
  - 各模块操作列移除 `fixed="right"`，表格横向滚动；分页移动端精简为 `prev,pager,next`。
  - 搜索表单 `:inline="!isMobile"`，移动端纵向排列。
  - 看板栅格 `:xs="24" :sm="12" :md="6"`（统计卡）、`:xs="24" :md="16"/"8"`（图表），图表高度移动端压缩。
  - 新增 `composables/useMobile.js` 共享断点。
- **验证**：build 通过。✅

### 12. 看板统计请求不带认证头
- **现象**：dashboard 用原生 `axios.get('/api/admin/dashboard/stats')` 无 Authorization → 401，统计数据加载不到。
- **解决**：改用 `@/api/request` 实例。
- **验证**：build 通过（需浏览器实测确认统计渲染）。✅（后端已确认原接口 200，前端拦截器会自动带 token）

### 13. 门户登录角色字段名错误（本次新建门户时发现）
- **现象**：登录响应真实结构为 `data = { user:{...}, token }`，role 在 `data.user.role`。
- **解决**：门户 `App.vue` 取值 `data.user?.role || data.userInfo?.role`（兼容）。
- **验证**：实测 admin 登录返回 SUPER_ADMIN，跳转分流逻辑正确。✅

---

## 三、部署与测试环境问题

### 14. 跨端口跳转 token 无法共享
- **现象**：开发环境三端端口不同（5173/5174/5175），各自 localStorage 独立，门户登录后目标端仍视为未登录。
- **解决**：门户登录成功后整页跳转目标端并在 URL 携带 `?token=`（管理后台另带 `?role=`）；目标端 `utils/portal-entry.js`（`mountPortalToken()`）在 `main.js` 启动时读取、写入本地存储、`history.replaceState` 清除参数。生产环境 Nginx 同域部署下 localStorage 天然共享，此逻辑幂等无害。
- **验证**：模拟门户带 token 跳入 PC 端 URL 返回 200；后端登录 + 跨端接口调用 200。✅

### 15. PowerShell / cmd 转义破坏 BCrypt `$`
- **现象**：命令行内联 SQL 时 `$2a$10$...` 被变量展开破坏。
- **解决**：一律写 SQL 文件，用 `Get-Content -Raw | mysql` 管道执行。
- **验证**：密码回写成功。✅

### 16. 测试脚本将对象拼入 URL
- **现象**：`$psobject` 直接拼到 URL 出现 `;`，触发 Spring Security firewall 403，且失败后打印残留响应误判成功。
- **解决**：显式取 `.id` 字段并构造 URL；每个请求单独 try/catch 打印 HTTP 状态。
- **验证**：测试脚本输出准确。✅

---

## 三、部署与测试环境问题（续）

### 17. 门户生产登录未落地管理员角色（跳后台被踢回登录页）
- **现象**：门户 `redirectWithToken` 生产分支只跳 `target`（`/admin`）不带 `?role=`，且门户登录仅 `setToken`。生产同域下 localStorage 共享 token，但后台 `requiresAdmin` 依赖 `stray_animal_admin_role`（门户从未写入）→ 管理员从门户登录跳 `/admin/dashboard` 被判定非管理员踢回登录页。
- **解决**：门户 `App.vue` `handleLogin` 中，role 为 ADMIN/SUPER_ADMIN 时同步 `localStorage.setItem('stray_animal_admin_role', role)`（生产同域共享，后台可读到；开发跨端口时目标端 `mountPortalToken` 仍会按 URL `?role=` 再写一次，逻辑幂等）。
- **验证**：portal 重建成功（616ms），需生产联调浏览器实测确认。✅（代码级已修复）

### 18. 四端 vite base 为根路径（生产子路径部署白屏）
- **现象**：四端 `index.html` 资源引用绝对 `/assets/...`（vite 默认 base=`/`），而 Nginx 用 alias 把各端挂在 `/pc/ /h5/ /admin/ /portal/` 子路径下。生产访问 `https://域名/pc/` 会请求 `https://域名/assets/...`，Nginx 无此路由 → 404 白屏。
- **解决**：四端 `vite.config.js` 增加 `base: process.env.NODE_ENV === 'production' ? '/h5/'(/pc//admin//portal/) : '/'`——生产构建路径前缀与 Nginx alias 对齐，开发模式保持根路径不变。同时 Nginx 补 `location = /pc /h5 /admin /portal { return 301 .../; }` 兜底门户跳转不带尾斜杠的裸路径。
- **验证**：四端重建成功，dist/index.html 资源前缀已正确子路径化（`/h5/assets/`、`/pc/assets/`、`/admin/assets/`、`/portal/assets/`）。✅

### 19. docker-compose / nginx / README 未纳入门户
- **现象**：docker-compose 只挂三端 dist，nginx 无 `/portal/` 块、根路径 `301 /pc/`，README/deploy-guide 仍写三端。
- **解决**：docker-compose 挂 `frontend-portal/dist`；nginx 加 `/portal/` alias 块、根路径改 `301 /portal/`；README 与 deploy-guide 同步四端（架构/技术栈/项目结构/快开/构建/访问地址/部署步骤/架构图）。
- **验证**：本机无 docker CLI，`docker compose config` 无法运行；已逐行核对 YAML（volumes 新增行缩进对齐），文档一致性通过检查。✅（代码级）

---

## 四、进行中 / 规划项

### 17. 统一入口门户（frontend-portal）＋角色分流＋后台移动适配
- 已实现（见 issue 11/13/14 相关联部分）：新建 `frontend-portal`（5176），设备自动识别（`matchMedia(max-width:768px)` + UA）分流手机→H5、电脑→PC；门户承载登录并按角色分流（ADMIN/SUPER_ADMIN→管理后台、普通用户→对应设备用户端）；管理后台移动端适配完成。
- **待后续人工确认**：
  - 浏览器实测设备分流、登录分流、后台抽屉菜单与弹窗在 375px 下的实际交互。
  - 生产 Nginx 路径（`/h5` `/pc` `/admin` `/portal`）与 `.env.production` 的 VITE_H5_URL / VITE_PC_URL / VITE_ADMIN_URL 是否按部署调整。
  - 门户「游客浏览」用 `window.open` 而非整页跳转，是否要改为同页跳转。

### 18. 补充功能（规划）
- H5/PC 前端「资讯浏览」、收藏功能、图片懒加载与骨架屏细化。
- 管理后台 ECharts 图表真实数据趋势接口（`/api/admin/dashboard/trend` 等）若后端未提供需补齐。
- 管理后台批量删除/批量导出。

---

## 五、验证方法速查

- 后端：`cd backend; mvn clean compile spring-boot:run`（后台运行）；`POST /api/auth/login` 探活。
- 前端：`npm run dev`（H5 5173 / PC 5174 / Admin 5175 / Portal 5176）；构建 `npm run build`。
- API 测试：PowerShell `Invoke-RestMethod` 携带 `Authorization: Bearer <token>`；SQL 用 `Get-Content -Raw | mysql`。
- 移动端验证：浏览器 DevTools 375px 设备模拟访问各端。