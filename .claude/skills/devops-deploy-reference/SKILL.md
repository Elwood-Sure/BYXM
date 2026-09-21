---
name: devops-deploy-reference
description: Docker 容器化部署与 Nginx 反向代理参考手册。覆盖 Docker Compose 多容器编排（SpringBoot + MySQL + Redis + Nginx + 三套前端静态资源）、Dockerfile 镜像构建（多阶段构建）、Nginx 动静分离（前端静态资源直接响应 + API 反向代理）、HTTPS 证书配置、gzip 压缩。Make sure to use this skill whenever the user writes Dockerfile, docker-compose.yml, nginx.conf, or mentions Docker/容器化/部署/Nginx/HTTPS/动静分离. Also trigger on deployment, production config, container orchestration, or reverse proxy configuration.
---

# Docker 容器化部署与 Nginx 反向代理参考手册

基于 CLAUDE.md 部署方案（Docker + Docker Compose + Nginx），整合以下 2 个官方仓库的核心知识。

---

## 一、仓库与用途

| 仓库 | 用途 | 本项目匹配点 |
|------|------|-------------|
| [docker/awesome-compose](https://github.com/docker/awesome-compose) | Docker Compose 官方示例集 | SpringBoot + MySQL + Redis + Nginx 多容器编排标准模板，含 `depends_on`、`healthcheck`、`volumes`、`networks` 配置 |
| [nginx/nginx](https://github.com/nginx/nginx) | Nginx 官方仓库 | 动静分离（`location /api/` → SpringBoot，`location /` → 静态资源）、HTTPS 证书配置、gzip 压缩配置 |

---

## 二、关键代码模式

### 2.1 完整 docker-compose.yml

```yaml
version: '3.8'

services:
  # MySQL 数据库
  mysql:
    image: mysql:8.0
    container_name: stray_mysql
    restart: always
    environment:
      MYSQL_ROOT_PASSWORD: ${DB_PASSWORD}
      MYSQL_DATABASE: stray_animal
      MYSQL_USER: ${DB_USERNAME}
      MYSQL_PASSWORD: ${DB_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
      - ./sql/init.sql:/docker-entrypoint-initdb.d/01-init.sql
      - ./sql/seed.sql:/docker-entrypoint-initdb.d/02-seed.sql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-u", "root", "-p${DB_PASSWORD}"]
      interval: 10s
      timeout: 5s
      retries: 5

  # Redis 缓存
  redis:
    image: redis:7-alpine
    container_name: stray_redis
    restart: always
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    command: redis-server --appendonly yes
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 10s
      timeout: 3s
      retries: 5

  # SpringBoot 后端
  backend:
    build:
      context: ./backend
      dockerfile: Dockerfile
    container_name: stray_backend
    restart: always
    environment:
      SPRING_PROFILES_ACTIVE: prod
      DB_HOST: mysql
      DB_PORT: 3306
      DB_USERNAME: ${DB_USERNAME}
      DB_PASSWORD: ${DB_PASSWORD}
      REDIS_HOST: redis
      REDIS_PORT: 6379
      JWT_SECRET: ${JWT_SECRET}
    ports:
      - "8080:8080"
    depends_on:
      mysql:
        condition: service_healthy
      redis:
        condition: service_healthy
    volumes:
      - upload_data:/app/uploads

  # Nginx 反向代理 + 静态资源
  nginx:
    image: nginx:alpine
    container_name: stray_nginx
    restart: always
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf:ro
      - ./frontend-pc/dist:/usr/share/nginx/html/pc:ro
      - ./frontend-h5/dist:/usr/share/nginx/html/h5:ro
      - ./frontend-admin/dist:/usr/share/nginx/html/admin:ro
      - ./ssl:/etc/nginx/ssl:ro
    depends_on:
      - backend

volumes:
  mysql_data:
  redis_data:
  upload_data:

networks:
  default:
    name: stray_animal_network
```

### 2.2 Dockerfile（后端多阶段构建）

```dockerfile
# 第一阶段：Maven 构建
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# 第二阶段：JRE 运行
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 2.3 Nginx 完整配置

```nginx
worker_processes  auto;

events {
    worker_connections  1024;
}

http {
    include       mime.types;
    default_type  application/octet-stream;

    # Gzip 压缩
    gzip  on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml text/javascript image/svg+xml;
    gzip_min_length  1000;
    gzip_comp_level  6;

    # 限流：每个 IP 每秒最多 10 个 API 请求
    limit_req_zone $binary_remote_addr zone=api_limit:10m rate=10r/s;

    # 后端 API 上游
    upstream backend_api {
        server backend:8080;
    }

    # HTTPS 服务器
    server {
        listen       443 ssl http2;
        server_name  example.com;

        ssl_certificate      /etc/nginx/ssl/fullchain.pem;
        ssl_certificate_key  /etc/nginx/ssl/privkey.pem;
        ssl_protocols        TLSv1.2 TLSv1.3;
        ssl_ciphers          HIGH:!aNULL:!MD5;

        # API 动态请求 → 反向代理到 SpringBoot
        location /api/ {
            limit_req zone=api_limit burst=20 nodelay;
            proxy_pass          http://backend_api;
            proxy_set_header    Host              $host;
            proxy_set_header    X-Real-IP         $remote_addr;
            proxy_set_header    X-Forwarded-For   $proxy_add_x_forwarded_for;
            proxy_set_header    X-Forwarded-Proto $scheme;

            # 文件上传限制
            client_max_body_size 20m;
        }

        # PC 用户端静态资源
        location /pc/ {
            alias   /usr/share/nginx/html/pc/;
            try_files $uri $uri/ /pc/index.html;
            expires 30d;
        }

        # H5 移动端静态资源
        location /h5/ {
            alias   /usr/share/nginx/html/h5/;
            try_files $uri $uri/ /h5/index.html;
            expires 30d;
        }

        # PC 管理后台静态资源
        location /admin/ {
            alias   /usr/share/nginx/html/admin/;
            try_files $uri $uri/ /admin/index.html;
            expires 30d;
        }

        # 根路径重定向到 PC 用户端
        location / {
            return 301 /pc/;
        }
    }

    # HTTP → HTTPS 重定向
    server {
        listen       80;
        server_name  example.com;
        return       301 https://$host$request_uri;
    }
}
```

### 2.4 各前端 Nginx 路由策略

```
浏览器访问路径          →  Nginx 映射                          → Vue Router（SPA 模式）
/pc/                    →  /usr/share/nginx/html/pc/index.html  →  PC 用户端首页
/pc/animals             →  /usr/share/nginx/html/pc/index.html  →  PC 用户端动物列表
/h5/                    →  /usr/share/nginx/html/h5/index.html  →  H5 移动端首页
/admin/                 →  /usr/share/nginx/html/admin/index.html → 管理后台登录页
/api/animals            →  http://backend:8080/api/animals       →  SpringBoot API
/api/admin/adoption     →  http://backend:8080/api/admin/...     →  管理端 API
```

### 2.5 前端生产环境配置

```bash
# frontend-pc/.env.production
VITE_API_BASE_URL=/api   # Nginx 同域反代，消除跨域
```

```bash
# frontend-h5/.env.production
VITE_API_BASE_URL=/api
```

```bash
# frontend-admin/.env.production
VITE_API_BASE_URL=/api
```

### 2.6 各前端 Vite 构建命令

```bash
# PC 用户端
cd frontend-pc && npm run build    # 输出 dist/ → 部署到 /usr/share/nginx/html/pc/

# H5 移动端
cd frontend-h5 && npm run build    # 输出 dist/ → 部署到 /usr/share/nginx/html/h5/

# PC 管理后台
cd frontend-admin && npm run build # 输出 dist/ → 部署到 /usr/share/nginx/html/admin/
```

### 2.7 部署步骤

```bash
# 1. 克隆项目
git clone <repo-url> && cd stray-animal-platform

# 2. 配置环境变量（.env 文件，Docker Compose 读取）
echo "DB_USERNAME=stray_admin
DB_PASSWORD=<强密码>
JWT_SECRET=<256位随机字符串>" > .env

# 3. 构建前端静态资源
cd frontend-pc && npm install && npm run build && cd ..
cd frontend-h5 && npm install && npm run build && cd ..
cd frontend-admin && npm install && npm run build && cd ..

# 4. 启动全部容器
docker compose up -d

# 5. 验证
curl http://localhost/api/animals
```

### 2.8 application-prod.yml（生产环境后端配置）

```yaml
spring:
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/stray_animal?useSSL=true&serverTimezone=Asia/Shanghai
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}

jwt:
  secret: ${JWT_SECRET}     # 通过 Docker Compose environment 注入
  expiration: 86400000      # 24小时

file:
  upload:
    path: /app/uploads

logging:
  level:
    com.strayanimal: INFO
```

---

## 三、安全与性能约束

1. **HTTPS 强制**：生产环境必须启用 HTTPS，80 端口仅做重定向。
2. **API 限流**：`limit_req_zone` 限制每个 IP 每秒最多 10 个请求，防止恶意攻击。
3. **静态资源缓存**：`.js`/`.css`/图片资源设置 30 天浏览器缓存（`expires 30d`）。
4. **Gzip 压缩**：开启 gzip 减少传输体积，仅压缩 text/css/js/json/xml/svg。
5. **敏感信息保护**：数据库密码、JWT 密钥通过 Docker Compose `environment` + `.env` 文件注入，禁止硬编码。
6. **健康检查**：MySQL 和 Redis 配置 `healthcheck`，后端在依赖健康后才启动。
7. **文件上传限制**：Nginx `client_max_body_size 20m`，与后端校验保持一致。

---

## 四、使用时机

| 开发场景 | 参考章节 |
|---------|---------|
| 容器编排配置 | 2.1 docker-compose.yml |
| 后端镜像构建 | 2.2 Dockerfile |
| Nginx 动静分离 + 反向代理 | 2.3 Nginx 配置 |
| 前端 SPA 路由策略 | 2.4 路由映射 |
| 生产环境变量 | 2.5 前端 .env.production |
| 构建命令 | 2.6 Vite 构建 |
| 首次部署 | 2.7 部署步骤 |
| 生产后端配置 | 2.8 application-prod.yml |
| 安全与性能检查 | 三、约束清单 |