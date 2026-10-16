# 后端开发环境配置指南

## 环境变量配置方式

后端敏感配置（数据库密码、JWT 密钥等）全部通过环境变量注入，不在配置文件中明文存储。
以下提供两种配置方式，**推荐使用方式一（EnvFile 插件）**。

---

## 方式一：使用 EnvFile 插件（推荐）

### 1. 安装 EnvFile 插件

1. 打开 IDEA → `File` → `Settings` → `Plugins`
2. 搜索 `EnvFile` 并安装
3. 重启 IDEA

### 2. 准备 .env 文件

```bash
cd backend
copy .env.example .env
```

然后用编辑器打开 `.env`，修改为你的实际配置（至少修改 `DB_PASSWORD`）。

### 3. 配置 Run Configuration

1. 点击右上角启动配置下拉框 → `Edit Configurations...`
2. 找到 `StrayAnimalApplication`（Spring Boot 启动项）
3. 切换到 `EnvFile` 标签页（如果没有，说明插件没装好或没启用）
4. 勾选 `Enable EnvFile`
5. 点击 `+` 号，选择 `backend/.env` 文件
6. 点击 `Apply` → `OK`
7. 重新启动应用

---

## 方式二：手动配置环境变量

如果你不想安装插件，可以直接在 Run Configuration 中手动填入：

1. 点击右上角启动配置下拉框 → `Edit Configurations...`
2. 找到 `StrayAnimalApplication`
3. 在 `Configuration` 标签页中，找到 `Environment variables`
4. 点击右侧的 `...` 或输入框
5. 点击 `+` 号，依次添加以下变量：

| 变量名 | 示例值 | 必填 |
|--------|--------|------|
| `DB_USERNAME` | `root` | ✅ |
| `DB_PASSWORD` | `root123456` | ✅ |
| `JWT_SECRET` | `你的JWT密钥（随便一串长字符串即可）` | ✅ |
| `DB_HOST` | `localhost` | ❌（默认 localhost） |
| `DB_PORT` | `3306` | ❌（默认 3306） |
| `REDIS_HOST` | `localhost` | ❌ |
| `REDIS_PORT` | `6379` | ❌ |
| `FILE_UPLOAD_PATH` | `D:/BYXM/uploads/` | ❌ |

6. 点击 `OK` → `Apply` → `OK`
7. 重新启动应用

---

## 方式三：Windows 系统环境变量（不推荐）

如果以上两种方式都不行，可以设置 Windows 系统环境变量：

1. `Win + R` → 输入 `sysdm.cpl` → 回车
2. 点击 `高级` → `环境变量`
3. 在用户变量中点击 `新建`，分别添加 `DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`
4. 重启 IDEA（必须重启，否则不生效）

> ⚠️ 不推荐此方式，因为会影响所有项目，且修改后需要重启 IDEA。

---

## 验证配置是否生效

启动后，在控制台日志中搜索以下内容确认：

```
The following 1 profile is active: "dev"
```

并且没有类似以下的错误：

```
Could not resolve placeholder 'XXX' in value "${XXX}"
```

如果启动成功，访问 http://localhost:8080/doc.html 应该能看到 Knife4j 接口文档。

---

## 环境变量清单

### 必填项

| 变量名 | 说明 | 示例 |
|--------|------|------|
| `DB_USERNAME` | 数据库用户名 | `root` |
| `DB_PASSWORD` | 数据库密码 | `root123456` |
| `JWT_SECRET` | JWT 签名密钥（开发可以随便填，生产必须为随机长字符串） | `stray-animal-dev-xxx` |

### 可选项（有默认值）

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| `DB_HOST` | `localhost` | 数据库地址 |
| `DB_PORT` | `3306` | 数据库端口 |
| `REDIS_HOST` | `localhost` | Redis 地址 |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `FILE_UPLOAD_PATH` | `D:/BYXM/uploads/` | 文件上传目录 |
| `CORS_ALLOWED_ORIGINS` | 本地端口白名单 | 跨域允许的源 |
| `DRUID_MONITOR_USERNAME` | `admin` | Druid 监控台用户名 |
| `DRUID_MONITOR_PASSWORD` | `admin123` | Druid 监控台密码 |

---

## 安全说明

1. `.env` 文件包含真实密码，**绝对不能提交到 Git**（已在 `.gitignore` 中忽略）
2. `.env.example` 是模板文件，只包含示例值，可以安全提交
3. 生产环境的 JWT_SECRET 必须使用足够长的随机字符串（建议 32 位以上）
4. 生产环境请通过服务器环境变量或 Docker Secrets 注入敏感配置
