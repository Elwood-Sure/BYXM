# ============================================================
# 流浪动物救助领养平台 - 停止脚本（Docker 后端 + 本地前端）
# 用法：.\stop-docker.ps1
# ============================================================

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectRoot

function Write-Info    ($msg) { Write-Host "[INFO]  " -ForegroundColor Cyan -NoNewline; Write-Host $msg }
function Write-Success ($msg) { Write-Host "[OK]    " -ForegroundColor Green -NoNewline; Write-Host $msg }
function Write-Warn    ($msg) { Write-Host "[WARN]  " -ForegroundColor Yellow -NoNewline; Write-Host $msg }

Write-Host ""
Write-Host "==== 停止所有应用服务 ====" -ForegroundColor Magenta
Write-Host ""

# ---------- 停止 Docker 后端 ----------
Write-Info "停止后端容器..."
$container = docker ps -q -f name=stray_backend 2>&1
if ($container) {
    docker compose -f docker-compose-localdb.yml down
    Write-Success "后端容器已停止"
} else {
    Write-Warn "后端容器未运行"
}

# ---------- 停止前端 Node 进程 ----------
Write-Info "停止前端 Node 进程..."
$nodeProcesses = Get-Process -Name node -ErrorAction SilentlyContinue
if ($nodeProcesses) {
    $count = ($nodeProcesses | Measure-Object).Count
    Stop-Process -Name node -Force -ErrorAction SilentlyContinue
    Write-Success "已停止 $count 个 Node 进程"
} else {
    Write-Warn "没有运行中的 Node 进程"
}

Write-Host ""
Write-Success "所有应用服务已停止"
Write-Host ""
Write-Host "  提示：MySQL 和 Redis 保持运行（如需停止请手动操作）" -ForegroundColor DarkGray
Write-Host ""
