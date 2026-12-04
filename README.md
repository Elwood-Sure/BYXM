# 流浪动物救助领养平台（BYXM）

基于 **Spring Boot 3 + Vue 3** 的流浪动物救助与领养综合平台。面向校园/救助站场景，提供门户统一入口、移动端（H5）、桌面用户端（PC）、管理后台（Admin）四端应用，覆盖动物展示、领养全流程、救助上报、志愿者/工作人员派遣、家访与回访闭环、消息通知与数据看板。

---

## 1. 项目简介

| 端 | 路径（生产） | 本地开发端口 | 技术 | 使用者 |
|----|--------------|--------------|------|--------|
| **统一门户** | `/portal/` | 5176 | Vue 3 + Vite | 所有用户登录/注册/角色分流 |
| **H5 移动端** | `/h5/` | 5173 | Vue 3 + Vant | 手机端领养者、志愿者 |
| **PC 用户端** | `/` | 5174 | Vue 3 + Element Plus | 桌面领养者、志愿者 |
| **管理后台** | `/admin/` | 5175 | Vue 3 + Element Plus + ECharts | 管理员/工作人员 |
| **REST API** | `/api/` | 8080 | Spring Boot 3 + JWT | 四端共用 |

**业务主线：**  
门户登录 → 角色分流 → 动物浏览/救助上报 → 领养申请 → 管理端审核 → **发布家访任务** → 志愿者报名/投票 → 电子签协议 → 确认接宠 → **多次回访** → 归档结案 → 统计看板。

---

## 2. 技术栈

### 后端

| 层级 | 技术 | 说明 |
|------|------|------|
| 语言/框架 | Java 17 · Spring Boot 3 | REST API、依赖注入、定时任务 |
| 安全 | Spring Security + JWT + `@RequireRole` | 无状态认证、角色回查 DB |
| 持久层 | MyBatis-Plus 3.5 + MySQL 8 | Lambda 条件器、分页、逻辑删除 |
| 缓存 | Redis 7 | 图形/邮箱验证码、JWT 黑名单、缓存 |
| 文档 | Knife4j / Swagger | 在线接口文档 |
| 其他 | Druid、EasyExcel、Jakarta Mail | 连接池、导出、QQ 邮箱验证码 |
| 部署 | Docker Compose + Nginx | HTTPS、反向代理、静态托管 |

### 前端

| 组件 | 用途 |
|------|------|
| Vue 3 + Vite + Pinia + Vue Router | 四端 SPA |
| Vant | H5 |
| Element Plus | PC / Admin |
| ECharts | 管理端看板 |
| 高德地图 JS API | 定位、测距、静态图 |

---

## 3. 项目结构

```text
BYXM/
├── backend/                      # Spring Boot 后端
│   ├── src/main/java/com/strayanimal/
│   │   ├── controller/           # user/ + admin/ 分端接口
│   │   ├── service/ | impl/      # 业务层（状态机、消息、家访、回访）
│   │   ├── entity/ | mapper/     # MyBatis-Plus
│   │   ├── security/             # JWT、RequireRole AOP
│   │   └── task/                 # 定时任务（回访提醒）
│   ├── Dockerfile                # 多阶段：源码 → JRE 镜像
│   ├── Dockerfile.runtime        # 本地 JAR → 运行镜像
│   └── pom.xml
├── frontend-portal/              # 统一门户（登录/注册/分流）
├── frontend-h5/                  # 移动端
├── frontend-pc/                  # PC 用户端
├── frontend-admin/               # 管理后台
├── sql/                          # init.sql / seed.sql
├── ssl/                          # HTTPS 证书
├── deploy/                       # 部署与刷新脚本、Compose
│   ├── docker-compose.backend.yml  # IDEA：MySQL+Redis+Backend
│   ├── docker-compose.yml          # 全栈（可 build）
│   ├── 一键部署.ps1 | .cmd
│   └── 刷新后端.ps1                # 改代码后进 Docker
├── nginx.conf
├── docker-compose.yml            # 生产/演示全栈
├── .env.example
└── README.md
```

---

## 4. 核心功能

### 4.1 用户与认证
- 门户统一登录/注册（图形验证码 + QQ 邮箱验证码）
- 按角色分流：管理员 → 后台；用户 → H5/PC
- 各端独立 Token 键；生产禁止 URL 注入会话
- 找回密码、修改资料、头像上传

### 4.2 动物与地图
- 待领养/已领养、筛选搜索、图片预览
- 救助站三校区坐标（GCJ-02），高德官方 API：回中、驾车距离、静态图
- H5 测距+用户定位；PC 仅展示站址

### 4.3 领养全流程
```text
待审核 → 审核通过 → 家访中 → 家访通过(待签约) → 已签署协议
      → 已接宠 → 回访中 → 已完成 | 已拒绝 | 已撤回
```
- 申请、撤回、拒后重申
- **发布家访任务**、志愿者报名、**全员投票多数决**、平票管理员裁决
- **电子签**（协议全文 + 手写签名画布）
- 确认接宠、**多次回访**（方式/结论：良好|一般|异常）
- 归档结案（可编辑档案）

### 4.4 救助与志愿者
- 地图选点上报、处理流
- 志愿者报名 → 审核通过 = **工作人员**
- 工作台：被指派/可报名家访、投票录结果
- 回访提醒定时任务（7/15 天）+ 站内消息 + 预约日程

### 4.5 消息与日程
- 站内信分类、已读/未读、红点、轮询推送提醒
- 管理端消息管理与定向/全量推送
- 「我的预约日程」：家访、签约、接宠、回访提醒

### 4.6 管理端
- 看板：领养漏斗、回访完成率、逾期列表、结论分布、一键催办
- 动物/领养/救助/用户/志愿者/资讯/轮播/日志/设置
- 消息管理；导出 Excel

---

## 5. 快速开始

### 5.1 环境要求

| 工具 | 版本 |
|------|------|
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| Docker Desktop | 可选（推荐） |
| IDEA / VS Code | 开发 IDE |

### 5.2 方式一：IDEA（后端 Docker + 前端本地）— **推荐开发**

1. 复制环境变量：`.env.example` → `.env`，填写 DB/邮件等  
2. IDEA 运行 **「Compose · 后端全栈 (MySQL+Redis+Backend)」**  
   （或 `docker compose --env-file .env -f deploy/docker-compose.backend.yml up -d`）  
3. 运行 **「IDEA 本地开发 (前端四端)」** 或单独启动 Portal/PC/H5/Admin  
4. 修改 Java 后运行 **「刷新后端进 Docker (改代码后)」**  
5. 访问：

| 端 | 地址 |
|----|------|
| 门户 | http://localhost:5176 |
| PC | http://localhost:5174 |
| H5 | http://localhost:5173 |
| Admin | http://localhost:5175 |
| API | http://localhost:8080 |

### 5.3 方式二：Docker 一键全栈

```powershell
# 双击 deploy\一键部署.cmd 或：
powershell -ExecutionPolicy Bypass -File deploy\一键部署.ps1
```

入口：`https://localhost/` · `/h5/` · `/admin/` · `/portal/`

### 5.4 方式三：手动

```bash
# 1. 后端
cd backend && mvn -DskipTests package
docker build -f Dockerfile.runtime -t byxm-backend:latest .
cd .. && docker compose up -d

# 2. 前端（任一端）
cd frontend-pc && npm install && npm run dev
```

### 5.5 测试账号

| 账号 | 密码 | 角色 |
|------|------|------|
| `admin` | `admin123` | SUPER_ADMIN |
| `testuser` | `test123` | USER（演示申请人「张小明」） |
| `elwood` | 注册时自设 | USER（已通过志愿者=工作人员） |

数据库：Docker MySQL `localhost:3307`，库名 `stray_animal`。

---

## 6. 接口约定（便于 Postman）

- Base URL 开发：`http://localhost:8080`  
- 认证：`Authorization: Bearer <JWT>`  
- 统一响应：

```json
{ "code": 200, "message": "ok", "data": {} }
```

- 分页：`{ "total": 0, "page": 1, "size": 10, "records": [] }`  
- 在线文档：`http://localhost:8080/doc.html`（Knife4j）

---

## 7. Postman 接口测试

### 7.1 环境准备

1. 新建 Environment：

| Variable | Initial value |
|----------|----------------|
| `base_url` | `http://localhost:8080` |
| `token` | （登录后自动写入） |
| `captcha_uuid` | （获取验证码后写入） |
| `animal_id` | `1` |
| `apply_id` | （申请后写入） |

2. Collection 根级 **Authorization** 选 `Bearer Token`，变量 `{{token}}`。
3. 测试脚本（Tests）示例：登录后自动存 token：

```javascript
if (pm.response.code === 200) {
  const json = pm.response.json();
  if (json.data && json.data.token) {
    pm.environment.set("token", json.data.token);
  }
}
```

### 7.2 建议 Collection 结构

```text
BYXM API
├── 00 Auth          认证
├── 01 Animals       动物
├── 02 Adoption      领养全流程
├── 03 HomeVisit     家访任务/投票
├── 04 Rescue        救助
├── 05 Volunteer     志愿者/工作台
├── 06 Messages      消息
├── 07 Admin         管理端
└── 08 Config        配置/协议
```

### 7.3 核心用例（可直接导入手工执行）

> 路径中 `{{base_url}}` 为环境变量。需要登录的请求放在登录之后跑。

#### A. 认证

| 用例名 | Method | Path | Body | 期望 |
|--------|--------|------|------|------|
| 获取图形验证码 | GET | `{{base_url}}/api/auth/captcha` | - | `data.uuid`、`imageBase64`；Redis `captcha:{uuid}` |
| 发送邮箱验证码 | POST | `{{base_url}}/api/auth/send-code` | `{"email":"xx@yy.com"}` | code=200 |
| 注册 | POST | `{{base_url}}/api/auth/register` | `{"username","password","email","code"}` | code=200 |
| 登录 | POST | `{{base_url}}/api/auth/login` | `{"username","password","captchaKey","captchaCode"}` | 有 `token` 与 `userInfo.role` |
| 当前用户 | GET | `{{base_url}}/api/user/profile` | Header: Bearer | code=200 |

**登录示例（Tests 自动化）：**

```javascript
pm.test("登录成功", () => {
  pm.response.to.have.status(200);
  const j = pm.response.json();
  pm.expect(j.code).to.eql(200);
  pm.environment.set("token", j.data.token);
  pm.environment.set("userId", j.data.userInfo.id);
});
```

#### B. 动物

| 用例 | Method | Path | 说明 |
|------|--------|------|------|
| 列表 | GET | `/api/animals?page=1&size=10` | 公开；status 可筛选 |
| 详情 | GET | `/api/animals/{{animal_id}}` | 含 `imageUrls`、`lng`、`lat` |
| 地图点位 | GET | `/api/animals?size=100` | 校验坐标非空 |

#### C. 领养全流程（状态机）

| 步骤 | Method | Path | Body / 条件 |
|------|--------|------|-------------|
| 提交申请 | POST | `/api/adoption/apply` | `{animalId,applicantName,phone,address,housingType,hasExperience,reason}` |
| 我的申请 | GET | `/api/adoption/my?page=1&size=10` | 分页 |
| 申请详情 | GET | `/api/adoption/{{apply_id}}` | 归档信息 `archiveResult` |
| 撤回 | POST | `/api/adoption/{{apply_id}}/cancel` | 仅待审核 |
| 电子签 | POST | `/api/adoption/{{apply_id}}/sign` | `{signature?,signedAt?}`；状态→已签署 |
| 提交回访 | POST | `/api/adoption/{{apply_id}}/follow-up` | `{note,images?,followType,result}` |
| 回访列表 | GET | `/api/adoption/{{apply_id}}/follow-ups` | 多次记录 |
| 归档 | POST | `/api/adoption/{{apply_id}}/archive` | `{note,archiveResult}` |

**管理端审核（Admin Token）：**

| 用例 | Method | Path | Body |
|------|--------|------|------|
| 申请列表 | GET | `/api/admin/adoptions?page=1&size=10&status=&archiveResult=` | 筛选 |
| 审核 | POST | `/api/admin/adoptions/{{apply_id}}/review` | `{"status":"审核通过\|已拒绝","comment":"..."}` |
| 发布家访任务 | POST | `/api/admin/adoptions/{{apply_id}}/visit` | `{"visitTime":"2026-11-01 14:00:00","visitNote":"..."}` |
| 家访结果（管理裁决） | POST | `/api/admin/adoptions/{{apply_id}}/visit-result` | `{"passed":true,"note":"..."}` |
| 确认接宠 | POST | `/api/admin/adoptions/{{apply_id}}/pickup` | - |
| 完成/归档 | POST | `/api/admin/adoptions/{{apply_id}}/complete` | `{"note":"...","archiveResult":"良好"}` |
| 编辑归档 | PUT | `/api/admin/adoptions/{{apply_id}}/archive` | 同上 |
| 批量审核 | POST | `/api/admin/adoptions/batch/review` | `{"ids":[1,2],"status":"审核通过","comment":""}` |

#### D. 家访（工作人员）

| 用例 | Method | Path | 说明 |
|------|--------|------|------|
| 可报名家访 | GET | `/api/home-visits/open?page=1&size=20` | 仅工作人员 |
| 我的任务 | GET | `/api/home-visits/my` | assigned / joined |
| 报名 | POST | `/api/home-visits/{{apply_id}}/signup` | - |
| 取消报名 | DELETE | `/api/home-visits/{{apply_id}}/signup` | - |
| 投票录结果 | POST | `/api/home-visits/{{apply_id}}/result` | `{"passed":false,"note":"居住空间不足"}`（不通过必填 note） |

#### E. 救助

| 用例 | Method | Path |
|------|--------|------|
| 上报 | POST | `/api/rescues` |
| 列表/详情 | GET | `/api/rescues` · `/api/rescues/{{id}}` |
| 管理端处理 | POST | `/api/admin/rescues/{{id}}/handle\|resolve` |

#### F. 消息

| 用例 | Method | Path |
|------|--------|------|
| 列表 | GET | `/api/messages?page=1&size=10&type=&isRead=` |
| 未读数 | GET | `/api/messages/unread-count` |
| 已读/全读/删 | PATCH·DELETE | `/api/messages/{{id}}/read` · `/read-all` · `/{{id}}` |
| 管理端推送 | POST | `/api/admin/messages/send` `{"title","content","all":true,"userIds":[]}` |
| 消息管理 | GET | `/api/admin/messages?page=1&size=10` |

#### G. 系统

| 用例 | Method | Path |
|------|--------|------|
| 公开配置 | GET | `/api/config/all` |
| 用户协议 | GET | `/api/config/agreement/user` |
| 看板统计 | GET | `/api/admin/dashboard/stats` |
| 文件上传 | POST | `/api/user/upload`（form-data `file`） |

### 7.4 推荐断言（Tests）

```javascript
pm.test("业务成功", () => {
  pm.expect(pm.response.json().code).to.eql(200);
});

pm.test("分页结构完整", () => {
  const d = pm.response.json().data;
  pm.expect(d).to.have.property("total");
  pm.expect(d).to.have.property("records");
});

pm.test("状态合法", () => {
  const st = pm.response.json().data.status;
  pm.expect(["待审核","审核通过","家访中","家访通过","已签署协议","已接宠","回访中","已完成","已拒绝"])
    .to.include(st);
});
```

### 7.5 负面与安全用例

| 用例 | 期望 |
|------|------|
| 无 Token 调 `/api/admin/**` | 401/403 |
| USER Token 调 `/api/admin/adoptions` | 403 |
| 重复提交申请（待审核中） | code=500/409 业务冲突文案 |
| 不通过投票不填 reason | 业务失败 |
| 错误验证码登录 | 失败并刷新验证码 |
| 被拒后重新申请同一动物 | 允许（动物退回待领养） |

### 7.6 导出建议
- Collection 导出为 `BYXM-API.postman_collection.json` 交课程附件  
- Environment 导出勿含真实密码，可用 `{{password}}` 占位  

---

## 8. 部署说明

| 方式 | 命令/入口 |
|------|-----------|
| IDEA 开发 | Compose 后端栈 + 前端 `npm run dev` |
| 一键全栈 | `deploy\一键部署.cmd` |
| 改后端热更新 | `deploy\刷新后端.ps1` 或 IDEA「刷新后端进 Docker」 |
| 生产 | `docker compose up -d` + SSL 证书 |

Nginx：HTTPS、`/api` 反代、限流、gzip；前端 `dist` 卷挂载。详见 `DEPLOY.md` / `deploy/`。

---

## 9. 测试与验收清单（课设用）

- [✓] 注册/登录/角色分流  
- [✓] 动物列表详情图片与地图  
- [✓] 领养全状态机 + 拒后重申  
- [✓] 家访发布、报名、投票、平票裁决  
- [✓] 电子签与接宠  
- [✓] 多次回访、归档、看板统计  
- [✓] 消息红点、推送、日程  
- [✓] 权限：USER 不可进 `/api/admin/**`  
- [✓] Docker 一键部署脚本可重复执行  

---

## 10. 相关文档

| 文档 | 说明 |
|------|------|
| `QUICKSTART.md` | 最短路径启动 |
| `DEPLOY.md` | Docker/Nginx 部署 |
| `CLAUDE.md` | 项目约定与开发规范 |
| `docs/` | 审查报告、设计与计划 |

---

## 11. 许可证与说明

本项目用于课程设计 / 学习交流。部署公网前请修改默认密码与 JWT 密钥，关闭或保护 `doc.html` 接口文档。

**流浪动物救助领养平台** — 让每一个生命都能被温柔以待。
