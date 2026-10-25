# ============================================================
# 修改后端代码后 → 重新部署进 Docker（一键）
# 用法（仓库根目录）:
#   powershell -ExecutionPolicy Bypass -File deploy\刷新后端.ps1
#   .\deploy\刷新后端.ps1 -SkipTests
#   .\deploy\刷新后端.ps1 -Fast        # 本地 mvn + Dockerfile.runtime（更快）
#   .\deploy\刷新后端.ps1 -OnlyCompose  # 已 build 过镜像，只重启容器
# ============================================================
param(
  [switch]$SkipTests,
  [switch]$Fast,
  [switch]$OnlyCompose
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function Log($m, $c = "Cyan") { Write-Host "[$(Get-Date -Format HH:mm:ss)] $m" -ForegroundColor $c }

$compose = "deploy/docker-compose.backend.yml"
if (-not (Test-Path $compose)) {
  $compose = "docker-compose.yml"
}

Log "使用 Compose 文件: $compose"

if (-not $OnlyCompose) {
  if ($Fast) {
    Log "本地 Maven 打包..."
    Push-Location backend
    if ($SkipTests) {
      mvn -q -DskipTests package
    } else {
      mvn -q package
    }
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Maven 失败" }
    Pop-Location
    Log "构建镜像 (Dockerfile.runtime)..."
    docker build -f backend/Dockerfile.runtime -t byxm-backend:latest ./backend
    if ($LASTEXITCODE -ne 0) { throw "镜像构建失败" }
  } else {
    Log "Compose 多阶段构建后端（含源码编译）..."
    docker compose --env-file .env -f $compose build backend
    if ($LASTEXITCODE -ne 0) { throw "compose build 失败" }
  }
}

Log "重启 backend 容器..."
docker compose --env-file .env -f $compose up -d backend
if ($LASTEXITCODE -ne 0) { throw "compose up 失败" }

Log "等待 API..."
$ok = $false
for ($i = 1; $i -le 20; $i++) {
  Start-Sleep -Seconds 3
  try {
    $r = Invoke-WebRequest -Uri "http://localhost:8080/api/config/all" -UseBasicParsing -TimeoutSec 3
    if ($r.StatusCode -eq 200) { $ok = $true; break }
  } catch {}
}
if ($ok) {
  Log "✅ 后端已更新并就绪 http://localhost:8080" "Green"
} else {
  Log "API 未响应，请查看: docker logs stray_backend" "Yellow"
}
