# Docker 部署说明

本文档介绍如何使用 Docker Compose 一键部署流浪动物救助领养平台。

---

## 目录结构

```
BYXM/
├── backend/                # 后端 Spring Boot 项目
│   ├── src/
│   ├── pom.xml
│   ├── Dockerfile          # 后端 Docker 镜像构建文件
│   └── .dockerignore
├── frontend-h5/            # H5 移动端
│   └── dist/               # 构建产物（需先 npm run build）
├── frontend-pc/            # PC 用户端
│   └── dist/
├── frontend-admin/         # 管理后台
│   └── dist/
├── frontend-portal/        # 门户入口页（可选）
│   └── dist/
├── sql/
│   ├── init.sql            # 数据库初始化脚本
│   └── seed.sql            # 种子数据
├── ssl/
│   ├── fullchain.pem       # SSL 证书（自签名或正式）
│   └── privkey.pem         # SSL 私钥
├── nginx.conf              # Nginx 配置
├── docker-compose.yml      # Docker Compose 编排文件
├── .env.example            # 环境变量模板
├── build-all.ps1           # 一键构建脚本（Windows）
└── DEPLOY.md               # 本文档
```

---

## 一、环境要求

| 软件 | 版本要求 | 说明 |
|------|---------|------|
| Docker | ≥ 20.10 | 容器引擎 |
| Docker Compose | ≥ 2.0 | 容器编排 |
| 内存 | ≥ 4 GB | MySQL + Redis + 后端 + Nginx 运行所需 |
| 磁盘 | ≥ 5 GB | 镜像 + 数据卷 |

### 检查环境

```bash
docker --version
docker compose version
```

---

## 二、快速开始（3步部署）

### 第 1 步：构建项目

#### Windows 环境（推荐）

直接运行一键构建脚本：

```powershell
cd D:\BYXM
.\build-all.ps1
```

脚本会自动：
- 检查 Java / Maven / Node.js 环境
- 构建后端 Spring Boot JAR 包
- 安装前端依赖并构建三个前端项目的 dist
- 检查 Docker 部署所需文件

#### 手动构建

```bash
# 后端
cd backend
mvn package -DskipTests

# 前端 H5
cd ../frontend-h5
npm install
npm run build

# 前端 PC
cd ../frontend-pc
npm install
npm run build

# 前端管理后台
cd ../frontend-admin
npm install
npm run build
```

### 第 2 步：配置环境变量

复制 `.env.example` 为 `.env` 并根据实际情况修改：

```bash
cp .env.example .env
```

关键配置项：

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `DB_USERNAME` | stray | 数据库用户名 |
| `DB_PASSWORD` | stray123456 | 数据库密码（请务必修改） |
| `JWT_SECRET` | stray-animal-jwt-secret-key-2024-very-long-and-secure | JWT 密钥（生产环境必须修改） |

### 第 3 步：启动服务

```bash
docker compose up -d
```

等待所有服务启动完成（约 1-3 分钟）：

```bash
# 查看容器状态
docker compose ps

# 查看启动日志
docker compose logs -f
```

---

## 三、访问地址

启动成功后，通过以下地址访问：

| 应用 | 地址 | 说明 |
|------|------|------|
| PC 用户端 | http://localhost | 电脑端首页 |
| H5 移动端 | http://localhost/h5/ | 手机端（建议用手机或浏览器开发者工具移动端模式） |
| 管理后台 | http://localhost/admin/ | 管理员后台 |
| API 服务 | http://localhost/api/ | 后端 API |
| API 文档 | http://localhost/doc.html | Knife4j 在线接口文档 |
| MySQL | localhost:3307 | 数据库（宿主机端口，容器内 3306） |
| Redis | localhost:6379 | 缓存 |

> HTTPS 访问：https://localhost （自签名证书浏览器会提示不安全）

### 初始账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 超级管理员 | admin | admin123 |
| 普通用户 | testuser | test123 |

> ⚠️ **上线前必须修改默认密码！**

---

## 四、常用运维命令

### 服务管理

```bash
# 启动所有服务
docker compose up -d

# 停止所有服务
docker compose down

# 重启某个服务
docker compose restart backend

# 查看日志
docker compose logs -f           # 所有服务
docker compose logs -f backend   # 指定服务
docker compose logs -f --tail=100  # 最后100行
```

### 进入容器

```bash
# 进入后端容器
docker exec -it stray_backend sh

# 进入 MySQL
docker exec -it stray_mysql mysql -u root -p

# 进入 Redis
docker exec -it stray_redis redis-cli
```

### 数据备份

```bash
# 备份 MySQL 数据库
docker exec stray_mysql mysqldump -u root -p stray_animal > backup_$(date +%Y%m%d).sql

# 备份上传文件（直接复制数据卷目录）
docker run --rm -v stray_upload_data:/data -v ./backup:/backup alpine cp -r /data /backup/uploads
```

### 更新部署

```bash
# 1. 拉取最新代码
git pull

# 2. 重新构建
.\build-all.ps1    # Windows

# 3. 重新构建镜像并启动
docker compose up -d --build

# 只重建后端（前端静态文件不需要重启容器，挂载是实时的）
docker compose up -d --build backend
```

---

## 五、SSL 证书配置

### 开发/测试环境

项目已自带自签名证书（`ssl/fullchain.pem`、`ssl/privkey.pem`），可直接用于测试。
浏览器访问 HTTPS 会提示"不安全"，点击高级 → 继续访问即可。

### 生产环境

#### 方案一：Let's Encrypt 免费证书

在服务器上安装 certbot：

```bash
# Ubuntu/Debian
apt install certbot

# 生成证书
certbot certonly --standalone -d yourdomain.com

# 复制到项目 ssl 目录
cp /etc/letsencrypt/live/yourdomain.com/fullchain.pem ./ssl/
cp /etc/letsencrypt/live/yourdomain.com/privkey.pem ./ssl/

# 重启 Nginx
docker compose restart nginx
```

#### 方案二：商业证书

将证书服务商提供的证书和私钥分别重命名为 `fullchain.pem` 和 `privkey.pem`，放入 `ssl/` 目录，然后重启 Nginx。

### 自动续期（Let's Encrypt）

添加 crontab 定时任务：

```bash
0 3 * * * certbot renew --quiet && docker compose -f /path/to/docker-compose.yml restart nginx
```

---

## 六、数据持久化

所有数据通过 Docker 命名卷持久化，删除容器不会丢失数据：

| 数据卷 | 用途 | 容器内路径 |
|--------|------|-----------|
| `stray_mysql_data` | MySQL 数据 | `/var/lib/mysql` |
| `stray_redis_data` | Redis 数据 | `/data` |
| `stray_upload_data` | 上传文件 | `/app/uploads` |

查看数据卷：

```bash
docker volume ls | grep stray
```

---

## 七、端口说明

| 宿主机端口 | 容器端口 | 服务 | 说明 |
|-----------|---------|------|------|
| 80 | 80 | Nginx | HTTP 访问 |
| 443 | 443 | Nginx | HTTPS 访问 |
| 8080 | 8080 | 后端 | API 服务（可通过 Nginx 代理，也可直接访问） |
| 3307 | 3306 | MySQL | 数据库（宿主机用 3307 避免与本地 MySQL 冲突） |
| 6379 | 6379 | Redis | 缓存 |

> 生产环境建议在防火墙中只开放 80 和 443 端口，其他端口限制 IP 访问。

---

## 八、Nginx 路由规则

| 路径 | 指向 | 说明 |
|------|------|------|
| `/` | frontend-pc/dist | PC 用户端（首页） |
| `/h5/` | frontend-h5/dist | H5 移动端 |
| `/admin/` | frontend-admin/dist | 管理后台 |
| `/portal/` | frontend-portal/dist | 门户入口页 |
| `/api/` | backend:8080 | 后端 API（反向代理） |
| `/doc.html` | backend:8080 | Knife4j 接口文档 |
| `/uploads/` | backend:8080 | 上传文件访问 |
| `/webjars/` | backend:8080 | Knife4j 静态资源 |
| `/v3/` | backend:8080 | OpenAPI 规范 |

---

## 九、常见问题

### Q1: 启动后访问 502 Bad Gateway

后端还没启动完成，等待约 30 秒后刷新。可以用 `docker compose logs backend` 查看后端启动日志。

### Q2: MySQL 启动失败，端口被占用

宿主机 3307 端口被占用，修改 `docker-compose.yml` 中 MySQL 的 ports 映射，例如改为 `"3308:3306"`。

### Q3: 前端页面空白

检查对应前端项目的 `dist/` 目录是否存在且有内容。如果没有，先运行构建：

```bash
cd frontend-pc && npm install && npm run build
```

### Q4: 上传文件后无法访问

确认 `upload_data` 数据卷挂载正常，后端容器内 `/app/uploads` 目录有文件。访问路径为 `/uploads/文件名`，由 Nginx 代理到后端。

### Q5: 修改了 .env 不生效

需要重新启动容器才能加载新的环境变量：

```bash
docker compose down
docker compose up -d
```

### Q6: 自签名证书浏览器提示不安全

这是正常现象。生产环境请使用受信任 CA 签发的证书（如 Let's Encrypt）。

---

## 十、性能调优建议

### 生产环境

1. **JVM 内存参数**：修改 `backend/Dockerfile` 中的 JVM 参数，根据服务器内存调整：
   ```dockerfile
   ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC"
   ```

2. **MySQL 配置**：数据量大时添加 MySQL 配置文件挂载：
   ```yaml
   volumes:
     - ./mysql/my.cnf:/etc/mysql/conf.d/my.cnf:ro
   ```

3. **Nginx 缓存**：为静态资源添加缓存配置，减轻后端压力。

4. **HTTPS 重定向**：生产环境可配置 HTTP 自动跳转到 HTTPS。

---

## 十一、安全建议

1. ✅ 修改所有默认密码（数据库、管理员账号）
2. ✅ 修改 JWT_SECRET 为足够长的随机字符串
3. ✅ 生产环境使用正式 SSL 证书
4. ✅ 防火墙只开放 80 和 443 端口
5. ✅ 定期备份数据库和上传文件
6. ✅ 及时更新 Docker 镜像修复安全漏洞
7. ✅ 开启操作日志审计（已内置）

---

如有问题，查看各服务日志定位：

```bash
# 查看所有服务日志
docker compose logs -f --tail=200
```
