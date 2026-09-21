# 流浪动物救助领养平台

## 项目简介

基于 **SpringBoot + Vue 3** 的流浪动物救助领养平台，采用前后端完全分离的四端架构（统一入口门户 + 三套业务前端），为流浪动物救助站提供完整的信息化解决方案。

### 四端架构

| 终端 | 技术栈 | 用户群体 | 核心功能 |
|------|--------|----------|----------|
| **统一入口门户** | Vue 3 + 自绘 | 全部访客 | 设备自动分流（手机→H5、电脑→PC）、统一登录、角色分流（管理员→后台） |
| **H5 移动用户端** | Vue 3 + Vant UI | 手机端领养者 | 浏览动物、领养申请、救助上报、个人中心 |
| **PC 用户端** | Vue 3 + Element Plus | 桌面端领养者 | 动物检索、领养流程、救助上报、资讯浏览 |
| **PC 管理后台** | Vue 3 + Element Plus + ECharts | 救助站工作人员 | 动物管理、领养审核、救助处理、用户管理、数据看板 |

### 后端

SpringBoot 3.x 提供统一的 RESTful API 服务，Spring Security + JWT 无状态认证，MyBatis-Plus ORM，Redis 缓存，Knife4j API 文档。

---

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端语言 | Java | 17 |
| 后端框架 | SpringBoot | 3.x |
| ORM | MyBatis-Plus | 3.5.7 |
| 安全框架 | Spring Security + JWT | 无状态认证 |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis | 7.x |
| API 文档 | Knife4j | 4.5.0 |
| 连接池 | Druid | 1.2.20 |
| 容器化 | Docker + Docker Compose | - |
| 反向代理 | Nginx | alpine |

### 前端

| 终端 | 框架 | UI 组件库 | 构建工具 | 状态管理 | 路由 |
|------|------|-----------|----------|----------|------|
| Portal | Vue 3 | 自绘样式 | Vite | localStorage 分流 | 单页应用（设备/角色分流） |
| H5 | Vue 3 | Vant UI | Vite | Pinia | Vue Router 4 |
| PC | Vue 3 | Element Plus | Vite | Pinia | Vue Router 4 |
| Admin | Vue 3 | Element Plus | Vite | Pinia | Vue Router 4 |

---

## 项目结构

```
stray-animal-platform/
├── backend/                    # SpringBoot 后端
│   ├── src/main/java/          # Java 源码
│   ├── src/main/resources/     # 配置文件
│   ├── Dockerfile              # 后端镜像构建
│   └── pom.xml                 # Maven 依赖
├── frontend-h5/                # H5 移动用户端
├── frontend-pc/                # PC 用户端
├── frontend-admin/             # PC 管理后台
├── frontend-portal/            # 统一入口门户（设备分流 + 角色分流 + 登录）
├── sql/                        # 数据库脚本
│   ├── init.sql                # 建库建表 + 初始化数据
│   └── seed.sql                # 测试数据
├── docs/                       # 文档
│   ├── er-diagram.md           # 数据库 ER 图
│   ├── api-reference.md        # API 接口文档
│   └── deploy-guide.md         # 部署指南
├── docker-compose.yml          # Docker 容器编排
├── nginx.conf                  # Nginx 配置
└── README.md                   # 项目说明
```

---

## 快速开始

### 环境要求

- JDK 17+
- Node.js 18+
- MySQL 8.0
- Redis 7.x
- Docker & Docker Compose（生产部署）

### 本地开发

**1. 启动后端**

```bash
cd backend
# 修改 application-dev.yml 中数据库/Redis 连接信息
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**2. 启动前端（四个终端）**

```bash
# 统一入口门户 (http://localhost:5176)
cd frontend-portal && npm install && npm run dev

# H5 移动端 (http://localhost:5173)
cd frontend-h5 && npm install && npm run dev

# PC 用户端 (http://localhost:5174)
cd frontend-pc && npm install && npm run dev

# PC 管理后台 (http://localhost:5175)
cd frontend-admin && npm install && npm run dev
```

### Docker 一键部署

详见 [部署指南](docs/deploy-guide.md)。

```bash
# 1. 配置环境变量
cp .env.example .env  # 编辑 .env 设置数据库密码和 JWT 密钥

# 2. 构建前端
cd frontend-portal && npm install && npm run build && cd ..
cd frontend-pc && npm install && npm run build && cd ..
cd frontend-h5 && npm install && npm run build && cd ..
cd frontend-admin && npm install && npm run build && cd ..

# 3. 启动
docker compose up -d
```

---

## 核心业务流程

### 动物状态流转

```
待领养 ──(领养审核通过)──▶ 已领养
```

### 领养申请状态流转

```
待审核 ──▶ 审核通过 ──▶ 已签署协议
        └──▶ 已拒绝（终态）
```

### 救助信息状态流转

```
待处理 ──▶ 处理中 ──▶ 已救助 ──▶ 已结案
                  └──▶ 无法处理（终态）
```

---

## 访问地址

| 端 | 本地开发 | 生产环境 |
|----|----------|----------|
| 统一入口门户 | `http://localhost:5176` | `https://your-domain.com/portal/` |
| PC 用户端 | `http://localhost:5174` | `https://your-domain.com/pc/` |
| H5 移动端 | `http://localhost:5173` | `https://your-domain.com/h5/` |
| PC 管理后台 | `http://localhost:5175` | `https://your-domain.com/admin/` |
| API 文档 | `http://localhost:8080/swagger-ui.html` | 生产环境建议关闭 |
| API 地址 | `http://localhost:8080/api/` | `https://your-domain.com/api/` |

---

## 默认管理员账号

数据库初始化时自动创建（`sql/init.sql`）:

- 用户名: `admin`
- 密码: `admin123`（首次登录后请立即修改）

---

## 文档链接

- [API 接口文档](docs/api-reference.md)
- [数据库 ER 图](docs/er-diagram.md)
- [部署指南](docs/deploy-guide.md)

---

## 许可证

本项目为毕业设计 / 课程项目，仅供学习参考。