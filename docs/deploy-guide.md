# 部署指南

## 环境要求

| 软件 | 最低版本 | 说明 |
|------|----------|------|
| Docker | 24.0+ | 容器运行时 |
| Docker Compose | 2.20+ | 容器编排（随 Docker Desktop 安装） |
| Node.js | 18.x LTS | 前端构建（npm） |
| Git | 2.x | 源码克隆 |

**硬件建议**:
- CPU: 2 核及以上
- 内存: 4 GB 及以上（Docker 容器运行至少需要 2 GB）
- 磁盘: 20 GB 以上可用空间

---

## 快速开始（5 步部署）

### 步骤 1: 克隆项目

```bash
git clone <仓库地址> stray-animal-platform
cd stray-animal-platform
```

### 步骤 2: 配置环境变量

在项目根目录创建 `.env` 文件（**不要将此文件提交到 Git**）:

```bash
DB_USERNAME=stray_admin
DB_PASSWORD=<你的强密码，至少 12 位>
JWT_SECRET=<256 位随机字符串>
```

生成 JWT 密钥示例:

```bash
# Linux / macOS
openssl rand -base64 32

# Windows PowerShell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
```

### 步骤 3: 构建前端静态资源

```bash
# 进入统一入口门户目录，安装依赖并构建
cd frontend-portal
npm install
npm run build
cd ..

# 进入 PC 用户端目录，安装依赖并构建
cd frontend-pc
npm install
npm run build
cd ..

# 进入 H5 移动端目录，安装依赖并构建
cd frontend-h5
npm install
npm run build
cd ..

# 进入 PC 管理后台目录，安装依赖并构建
cd frontend-admin
npm install
npm run build
cd ..
```

构建产物说明:
- `frontend-portal/dist/` → 统一入口门户静态文件
- `frontend-pc/dist/` → PC 用户端静态文件
- `frontend-h5/dist/` → H5 移动端静态文件
- `frontend-admin/dist/` → PC 管理后台静态文件

### 步骤 4: 配置 SSL 证书（HTTPS）

将 SSL 证书文件放入 `ssl/` 目录（正式部署前请替换为真实证书）:

```
ssl/
├── fullchain.pem    # 证书链文件
└── privkey.pem      # 私钥文件
```

**本地开发测试**: 可生成自签名证书或暂时注释 `nginx.conf` 中 SSL 相关配置，仅使用 80 端口。

### 步骤 5: 启动全部容器

```bash
docker compose up -d
```

首次启动会自动:
1. 拉取 `mysql:8.0`、`redis:7-alpine`、`nginx:alpine` 基础镜像
2. 构建 `backend` 镜像（Maven 编译 + JRE 运行镜像）
3. MySQL 自动执行 `sql/init.sql` 和 `sql/seed.sql` 初始化数据库
4. 等待 MySQL 和 Redis 健康检查通过后启动后端
5. Nginx 最后启动，挂载四套前端静态资源（门户 + 三端）

---

## 验证部署

### 检查容器状态

```bash
docker compose ps
```

预期输出:

```
NAME             STATUS                    PORTS
stray_mysql      Up (healthy)              0.0.0.0:3306->3306/tcp
stray_redis      Up (healthy)              0.0.0.0:6379->6379/tcp
stray_backend    Up                        0.0.0.0:8080->8080/tcp
stray_nginx      Up                        0.0.0.0:80->80/tcp, 0.0.0.0:443->443/tcp
```

### 验证后端 API

```bash
# 测试公开接口
curl http://localhost/api/public/animals

# 或通过 HTTPS
curl -k https://localhost/api/public/animals
```

### 浏览器访问

| 端 | 地址 | 说明 |
|----|------|------|
| 统一入口门户 | `https://localhost/portal/` | 设备分流 + 登录 + 角色分流（`/` 自动跳转至此） |
| PC 用户端 | `https://localhost/pc/` | 领养者使用的 Web 端 |
| H5 移动端 | `https://localhost/h5/` | 手机浏览器访问 |
| PC 管理后台 | `https://localhost/admin/` | 管理员登录后台 |
| API 文档 | `http://localhost:8080/swagger-ui.html` | Knife4j 接口文档 |

---

## 容器架构说明

```
浏览器
  │
  ▼
┌───────────────────────────────────────────────┐
│  Nginx (:80 / :443)                            │
│  ├─ /api/     → proxy → backend:8080           │
│  ├─ /portal/  → alias → frontend-portal/dist   │
│  ├─ /pc/      → alias → frontend-pc/dist       │
│  ├─ /h5/      → alias → frontend-h5/dist       │
│  └─ /admin/   → alias → frontend-admin/dist    │
└──────────────────┬────────────────────────────┘
               │
               ▼
┌──────────────────────┐
│  SpringBoot (:8080)  │
│  ├─ JDBC → MySQL     │
│  └─ Redis 客户端      │
└──────┬───────┬───────┘
       │       │
       ▼       ▼
┌──────────┐ ┌──────────────┐
│ MySQL    │ │ Redis (7.x)  │
│ (8.0)    │ │ Cache/Token  │
└──────────┘ └──────────────┘
```

---

## 常用运维命令

### 查看日志

```bash
# 查看所有容器日志（实时跟踪）
docker compose logs -f

# 查看指定服务日志
docker compose logs -f backend
docker compose logs -f nginx

# 查看最近 100 行日志
docker compose logs --tail 100 backend
```

### 重启服务

```bash
# 重启后端（代码更新后）
docker compose restart backend

# 重启全部
docker compose restart

# 重新构建并启动（pom.xml / Dockerfile 变更后）
docker compose up -d --build backend
```

### 停止与清理

```bash
# 停止全部容器
docker compose down

# 停止并删除数据卷（⚠ 会清空数据库和 Redis 数据）
docker compose down -v

# 仅停止不删除
docker compose stop
```

### 进入容器调试

```bash
# 进入后端容器
docker compose exec backend sh

# 进入 MySQL 容器
docker compose exec mysql mysql -u root -p
```

---

## 配置说明

### 环境变量完整清单

所有环境变量通过项目根目录 `.env` 文件定义，Docker Compose 自动读取。

| 变量 | 说明 | 必填 | 示例 |
|------|------|------|------|
| `DB_USERNAME` | MySQL 用户名 | 是 | `stray_admin` |
| `DB_PASSWORD` | MySQL 密码 | 是 | `Str0ng!Passw0rd` |
| `JWT_SECRET` | JWT 签名密钥（≥256 位） | 是 | (64 字符 Base64 字符串) |

### 后端 application-prod.yml 内部环境变量

| 变量 | 默认值 | 说明 | 注入位置 |
|------|--------|------|----------|
| `DB_HOST` | `localhost` | MySQL 容器名 | docker-compose.yml backend environment |
| `DB_PORT` | `3306` | MySQL 端口 | docker-compose.yml |
| `DB_USERNAME` | - | 数据库用户名 | docker-compose.yml + .env |
| `DB_PASSWORD` | - | 数据库密码 | docker-compose.yml + .env |
| `REDIS_HOST` | `localhost` | Redis 容器名 | docker-compose.yml |
| `REDIS_PORT` | `6379` | Redis 端口 | docker-compose.yml |
| `JWT_SECRET` | - | JWT 签名密钥 | docker-compose.yml + .env |
| `FILE_UPLOAD_PATH` | `/app/uploads` | 文件上传目录 | docker-compose.yml |
| `SPRING_PROFILES_ACTIVE` | `prod` | 激活的 Spring 配置 | docker-compose.yml |

### 端口映射

| 容器 | 内部端口 | 宿主机端口 | 说明 |
|------|----------|------------|------|
| Nginx | 80 | 80 | HTTP 入口 |
| Nginx | 443 | 443 | HTTPS 入口 |
| SpringBoot | 8080 | 8080 | API 服务（仅容器间通信时可关闭映射） |
| MySQL | 3306 | 3307 | 数据库（容器内 3306；宿主机映射到 3307，避免与本机 MySQL 冲突，生产环境建议仅容器间通信） |
| Redis | 6379 | 6379 | 缓存（生产环境建议仅容器间通信） |

> 安全建议：生产环境中，MySQL 和 Redis 端口不建议映射到宿主机，仅在容器网络内部通信。如需外部管理，通过 SSH 隧道或 VPN 访问。

### Nginx 性能配置

| 配置项 | 值 | 说明 |
|--------|-----|------|
| gzip | `on` | 开启文本压缩 |
| gzip_comp_level | `6` | 压缩等级（1-9，越大压缩率越高） |
| 静态资源缓存 | `expires 30d` | 浏览器缓存 30 天 |
| API 限流 | `10r/s` | 每 IP 每秒最多 10 个请求 |
| 文件上传限制 | `client_max_body_size 20m` | 与后端限制一致 |
| worker_connections | `1024` | 每个 worker 最大连接数 |

---

## 生产环境部署清单

部署前请逐项确认:

- [ ] 数据库密码已更换为强密码
- [ ] JWT_SECRET 已更换为 256 位以上随机字符串
- [ ] SSL 证书已替换为真实 CA 签发证书（非自签名）
- [ ] `.env` 文件已在 `.gitignore` 中，不会提交到仓库
- [ ] MySQL 容器端口未映射到外网
- [ ] Redis 容器端口未映射到外网（或已设置 `requirepass`）
- [ ] `springdoc.api-docs.enabled` 设为 `false`（生产环境关闭 API 文档公开）
- [ ] `knife4j.enable` 设为 `false`
- [ ] MyBatis-Plus SQL 日志已关闭（`NoLoggingImpl`）
- [ ] 已配置数据定期备份策略（MySQL dump + volumes 备份）
- [ ] 服务器防火墙仅开放 80 / 443 端口

---

## 常见问题

### Q: 前端构建后页面空白

A: 检查各前端 `.env.production` 中 `VITE_API_BASE_URL` 是否为 `/api`（走 Nginx 同域反代）。Vite 构建默认 base 为 `/`，如需子路径部署，需配置 `base` 选项。

### Q: 后端启动失败，连接 MySQL 超时

A: 确保 MySQL 健康检查已通过（`docker compose ps` 查看 MySQL 状态为 healthy），然后重启后端容器。

### Q: API 返回 401 Unauthorized

A: 确认 token 在 localStorage 中，请求头 `Authorization: Bearer <token>` 是否正确。token 有效期默认 24 小时。

### Q: 图片上传后无法访问

A: 确认 `upload_data` 卷已正确挂载，Nginx `/api/` 路径的反代配置正确。

### Q: Nginx 报 SSL 证书错误

A: 确保 `ssl/` 目录下存在 `fullchain.pem` 和 `privkey.pem`。若仅测试可注释 nginx.conf 中 SSL server 块。