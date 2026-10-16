# 🚀 项目快速上手指南

本文档帮助你在 5 分钟内把项目跑起来。

---

## 方式一：IDEA 一键启动（最推荐，开发调试首选）

### 前置条件

- ✅ JDK 17+
- ✅ Node.js 18+
- ✅ MySQL 8.0 已启动（端口 3306）
- ✅ Redis 已启动（端口 6379）
- ✅ 已导入数据库（`sql/init.sql`）

### 步骤

1. **用 IDEA 打开项目根目录** `D:\BYXM`

2. **等待 Maven 和 npm 依赖加载完成**（首次打开可能需要几分钟）

3. **启动 MySQL 和 Redis**（如果没启动的话）

4. **右上角运行配置下拉框选择 `All Services (一键启动全部)`**，点 ▶ 运行

5. 等待所有服务启动完成后访问：

   | 应用 | 地址 |
   |------|------|
   | H5 移动端 | http://localhost:5173 |
   | PC 用户端 | http://localhost:5174 |
   | 管理后台 | http://localhost:5175 |
   | API 文档 | http://localhost:8080/doc.html |

### 单个启动

也可以单独启动某个服务：

- `Backend (后端 API)` — 只启动后端
- `H5 (移动端)` — 只启动 H5
- `PC (用户端)` — 只启动 PC
- `Admin (管理后台)` — 只启动管理后台

### 修改配置

如果数据库用户名/密码不是默认的：

1. 点击右上角运行配置 → `Edit Configurations...`
2. 找到 `Backend (后端 API)`
3. 修改 `Environment variables` 中的 `DB_USERNAME` 和 `DB_PASSWORD`
4. 点击 `OK` 保存

---

## 方式二：PowerShell 脚本启动

适合不想开 IDEA 或快速预览效果。

```powershell
cd D:\BYXM

# 一键启动所有服务（MySQL + Redis + 后端 + 三端前端）
.\start-all.ps1

# 检查运行状态
.\check-status.ps1

# 停止所有应用服务
.\stop-all.ps1
```

---

## 方式三：Docker 一键部署

适合生产环境部署或不想装本地环境。

```powershell
cd D:\BYXM

# 1. 构建所有前端
.\build-all.ps1 -SkipBackend

# 2. 配置环境变量
Copy-Item .env.example .env
# 编辑 .env 修改密码

# 3. 启动
docker compose up -d
```

访问地址：

| 应用 | 地址 |
|------|------|
| PC 用户端 | http://localhost/ |
| H5 移动端 | http://localhost/h5/ |
| 管理后台 | http://localhost/admin/ |
| API 文档 | http://localhost/doc.html |

---

## 📋 IDEA 运行配置说明

### 配置文件位置

| 目录 | 配置 |
|------|------|
| `.idea/runConfigurations/` | 根项目的运行配置（全部5个） |
| `backend/.idea/runConfigurations/` | 后端单独项目的运行配置 |

### 配置列表

| 配置名 | 类型 | 端口 | 说明 |
|--------|------|------|------|
| `All Services (一键启动全部)` | Compound | - | 一键启动后端+三个前端 |
| `Backend (后端 API)` | Spring Boot | 8080 | 后端 API 服务，含 JWT/DB 环境变量 |
| `H5 (移动端)` | npm | 5173 | Vite 开发服务器 |
| `PC (用户端)` | npm | 5174 | Vite 开发服务器 |
| `Admin (管理后台)` | npm | 5175 | Vite 开发服务器 |

### 后端环境变量（已预置）

| 变量 | 值 | 说明 |
|------|-----|------|
| `DB_USERNAME` | `root` | 数据库用户名 |
| `DB_PASSWORD` | `root123456` | 数据库密码（如不同请修改） |
| `JWT_SECRET` | 开发专用密钥 | JWT 签名密钥 |
| `FILE_UPLOAD_PATH` | `D:/BYXM/uploads/` | 文件上传目录 |
| `SPRING_PROFILES_ACTIVE` | `dev` | 启用开发环境配置 |

---

## 🔑 测试账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 超级管理员 | `admin` | `admin123` |
| 普通用户 | `testuser` | `test123` |

---

## ❓ 常见问题

### 后端启动失败：Could not resolve placeholder 'JWT_SECRET'

环境变量没有注入。确认你用的是 IDEA 运行配置中 `Backend (后端 API)`，里面已经预置了环境变量。如果还是不行，检查：
- Run Configuration → Environment variables 里有没有这几个变量
- Active profiles 是否选了 `dev`

### 前端启动失败：找不到 npm

确认 Node.js 已安装并加入 PATH：
```bash
node --version
npm --version
```

### 数据库连接失败

1. 确认 MySQL 已启动：`netstat -ano | findstr 3306`
2. 确认数据库 `stray_animal` 已创建：
   ```bash
   mysql -u root -p < sql/init.sql
   ```
3. 确认运行配置中的数据库用户名密码正确

### Redis 连接失败

确认 Redis 已启动：
```bash
redis-cli ping
# 应返回 PONG
```

### 端口被占用

修改对应项目的 `vite.config.js` 或后端 `application.yml` 中的端口号。

---

## 📁 项目结构速览

```
BYXM/
├── backend/              # Spring Boot 后端
├── frontend-h5/          # H5 移动端（Vant UI）
├── frontend-pc/          # PC 用户端（Element Plus）
├── frontend-admin/       # 管理后台（Element Plus + ECharts）
├── frontend-portal/      # 门户入口页（可选）
├── sql/                  # 数据库脚本
├── .idea/                # IDEA 项目配置 + 运行配置
├── start-all.ps1         # 一键启动脚本
├── stop-all.ps1          # 停止脚本
├── build-all.ps1         # 构建脚本
├── docker-compose.yml    # Docker 编排
├── DEPLOY.md             # Docker 部署文档
└── QUICKSTART.md         # 本文档
```
