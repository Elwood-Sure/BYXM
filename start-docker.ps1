# ============================================================
# 流浪动物救助领养平台 - 一键启动脚本（Docker 后端 + 本地前端）
# 功能：
#   1. 检查环境（Docker/Java/Node/MySQL/Redis）
#   2. 启动 MySQL 和 Redis（本地）
#   3. 构建并启动后端（Docker 容器）
#   4. 安装依赖并启动三个前端（独立窗口）
# 用法：.\start-docker.ps1
# ============================================================

#Requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectRoot

# ---------- 颜色输出函数 ----------
function Write-Info    ($msg) { Write-Host "[INFO]  " -ForegroundColor Cyan -NoNewline; Write-Host $msg }
function Write-Success ($msg) { Write-Host "[OK]    " -ForegroundColor Green -NoNewline; Write-Host $msg }
function Write-Warn    ($msg) { Write-Host "[WARN]  " -ForegroundColor Yellow -NoNewline; Write-Host $msg }
function Write-Error   ($msg) { Write-Host "[ERROR] " -ForegroundColor Red -NoNewline; Write-Host $msg }
function Write-Section ($title) { Write-Host "" ; Write-Host "==== $title ====" -ForegroundColor Magenta }

# ---------- 端口检查函数 ----------
function Test-Port($port) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    return [bool]$conn
}

# ============================================================
Write-Section "第 1 步 / 共 5 步：环境检测"
# ============================================================

# Docker
try {
    $dockerVer = docker --version 2>&1
    Write-Success "Docker 已安装：$dockerVer"
} catch {
    Write-Error "未检测到 Docker，请先安装 Docker Desktop"
    exit 1
}

# Docker 运行状态
try {
    $null = docker info 2>&1
    Write-Success "Docker 正在运行"
} catch {
    Write-Error "Docker 未运行，请启动 Docker Desktop 后重试"
    exit 1
}

# Node.js
try {
    $nodeVer = node --version 2>&1
    Write-Success "Node.js 已安装：$nodeVer"
} catch {
    Write-Error "未检测到 Node.js，请先安装 Node.js 18+"
    exit 1
}

# MySQL 端口
if (Test-Port 3306) {
    Write-Success "MySQL 已启动（端口 3306）"
} else {
    Write-Warn "MySQL 未启动，正在尝试启动 MySQL 服务..."
    try {
        Start-Service MySQL80 -ErrorAction Stop
        Start-Sleep -Seconds 5
        if (Test-Port 3306) {
            Write-Success "MySQL 启动成功"
        } else {
            throw "端口仍未监听"
        }
    } catch {
        Write-Error "MySQL 启动失败，请手动启动 MySQL 服务"
        exit 1
    }
}

# Redis
if (Test-Port 6379) {
    Write-Success "Redis 已启动（端口 6379）"
} else {
    Write-Warn "Redis 未启动，正在尝试启动..."
    $redisPath = "D:\Redis\redis-server.exe"
    $redisConf = "D:\Redis\redis.windows.conf"
    if (Test-Path $redisPath) {
        Start-Process $redisPath -ArgumentList $redisConf -WindowStyle Hidden
        Start-Sleep -Seconds 3
        if (Test-Port 6379) {
            Write-Success "Redis 启动成功"
        } else {
            Write-Error "Redis 启动失败"
            exit 1
        }
    } else {
        Write-Error "未找到 Redis，请确认安装路径：$redisPath"
        exit 1
    }
}

# ============================================================
Write-Section "第 2 步 / 共 5 步：检查后端 Docker 镜像"
# ============================================================

$imageExists = docker images -q byxm-backend:latest 2>&1
if ($imageExists) {
    Write-Success "后端镜像已存在：byxm-backend:latest"
    $rebuild = Read-Host "是否重新构建镜像？(y/N)"
    if ($rebuild -eq 'y' -or $rebuild -eq 'Y') {
        Write-Info "正在重新构建后端镜像（使用本地 JAR）..."
        # 先本地 Maven 构建
        Write-Info "执行 Maven 打包..."
        Set-Location "$ProjectRoot\backend"
        mvn.cmd package -DskipTests -q
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Maven 打包失败"
            exit 1
        }
        Write-Success "Maven 打包完成"
        # Docker 构建
        docker build -f Dockerfile.runtime -t byxm-backend:latest .
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Docker 镜像构建失败"
            exit 1
        }
        Write-Success "后端镜像构建完成"
        Set-Location $ProjectRoot
    }
} else {
    Write-Warn "后端镜像不存在，开始构建..."
    # 检查 JAR 是否存在
    $jarPath = "$ProjectRoot\backend\target"
    if (-not (Get-ChildItem $jarPath -Filter "*.jar" -ErrorAction SilentlyContinue)) {
        Write-Info "JAR 包不存在，先执行 Maven 打包..."
        Set-Location "$ProjectRoot\backend"
        mvn.cmd package -DskipTests -q
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Maven 打包失败"
            exit 1
        }
        Write-Success "Maven 打包完成"
        Set-Location $ProjectRoot
    }
    Write-Info "构建 Docker 镜像..."
    Set-Location "$ProjectRoot\backend"
    docker build -f Dockerfile.runtime -t byxm-backend:latest .
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Docker 镜像构建失败"
        exit 1
    }
    Write-Success "后端镜像构建完成"
    Set-Location $ProjectRoot
}

# ============================================================
Write-Section "第 3 步 / 共 5 步：启动后端容器"
# ============================================================

# 检查 .env 文件
if (-not (Test-Path "$ProjectRoot\.env")) {
    Write-Warn ".env 文件不存在，从 .env.example 复制..."
    Copy-Item "$ProjectRoot\.env.example" "$ProjectRoot\.env"
    Write-Info "已创建 .env，请确认数据库密码正确（默认 root123456）"
}

# 停止旧容器
$existing = docker ps -aq -f name=stray_backend 2>&1
if ($existing) {
    Write-Info "检测到旧的后端容器，正在停止并移除..."
    docker rm -f stray_backend 2>&1 | Out-Null
}

# 启动后端容器（使用 localdb 模式）
Write-Info "启动后端容器..."
docker compose -f docker-compose-localdb.yml up -d backend
if ($LASTEXITCODE -ne 0) {
    Write-Error "后端容器启动失败"
    exit 1
}

Write-Info "等待后端初始化（约 30 秒）..."
$maxWait = 60
$waited = 0
$backendReady = $false
while ($waited -lt $maxWait) {
    Start-Sleep -Seconds 3
    $waited += 3
    try {
        $null = Invoke-WebRequest -Uri "http://localhost:8080/doc.html" -UseBasicParsing -TimeoutSec 2 -ErrorAction Stop
        $backendReady = $true
        break
    } catch {
        Write-Host "  等待中... ${waited}s" -ForegroundColor DarkGray
    }
}

if ($backendReady) {
    Write-Success "后端启动成功！"
} else {
    Write-Warn "后端启动超时（可能还在初始化），请稍后手动验证"
    Write-Info "查看日志命令：docker logs stray_backend -f"
}

# ============================================================
Write-Section "第 4 步 / 共 5 步：安装前端依赖（如需要）"
# ============================================================

$frontends = @(
    @{ Name = "H5 移动端";    Path = "frontend-h5"    },
    @{ Name = "PC 用户端";    Path = "frontend-pc"    },
    @{ Name = "管理后台";     Path = "frontend-admin" }
)

foreach ($fe in $frontends) {
    $nodeModules = "$ProjectRoot\$($fe.Path)\node_modules"
    if (-not (Test-Path $nodeModules)) {
        Write-Info "安装 $($fe.Name) 依赖..."
        Set-Location "$ProjectRoot\$($fe.Path)"
        npm.cmd install
        if ($LASTEXITCODE -ne 0) {
            Write-Warn "$($fe.Name) 依赖安装失败，请手动 npm install"
        } else {
            Write-Success "$($fe.Name) 依赖安装完成"
        }
    } else {
        Write-Success "$($fe.Name) 依赖已存在"
    }
}
Set-Location $ProjectRoot

# ============================================================
Write-Section "第 5 步 / 共 5 步：启动前端服务"
# ============================================================

$frontendPorts = @{
    "frontend-h5"    = 5173
    "frontend-pc"    = 5174
    "frontend-admin" = 5175
}

foreach ($fe in $frontends) {
    $port = $frontendPorts[$fe.Path]
    if (Test-Port $port) {
        Write-Warn "$($fe.Name) 端口 $port 已被占用，跳过启动"
        continue
    }
    Write-Info "启动 $($fe.Name)（端口 $port）..."
    $fePath = "$ProjectRoot\$($fe.Path)"
    Start-Process powershell.exe -ArgumentList "-NoExit", "-Command", "Set-Location '$fePath'; npm run dev" -WindowStyle Normal
}

Start-Sleep -Seconds 3

# ============================================================
Write-Section "启动完成！"
# ============================================================

Write-Host ""
Write-Host "  后端 API:    " -NoNewline ; Write-Host "http://localhost:8080" -ForegroundColor Cyan
Write-Host "  API 文档:    " -NoNewline ; Write-Host "http://localhost:8080/doc.html" -ForegroundColor Cyan
Write-Host "  H5 移动端:   " -NoNewline ; Write-Host "http://localhost:5173" -ForegroundColor Cyan
Write-Host "  PC 用户端:   " -NoNewline ; Write-Host "http://localhost:5174" -ForegroundColor Cyan
Write-Host "  管理后台:    " -NoNewline ; Write-Host "http://localhost:5175" -ForegroundColor Cyan
Write-Host ""
Write-Host "  测试账号：" -ForegroundColor Yellow
Write-Host "    超级管理员：admin / admin123"
Write-Host "    普通用户：  testuser / test123"
Write-Host ""
Write-Host "  停止命令：.\stop-docker.ps1" -ForegroundColor DarkGray
Write-Host "  状态检查：.\check-status.ps1" -ForegroundColor DarkGray
Write-Host ""
