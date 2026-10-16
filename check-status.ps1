# ============================================================
# 流浪动物救助领养平台 - 服务状态检查
# 用法：.\check-status.ps1
# ============================================================

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectRoot

function Write-Status($name, $running, $detail = "") {
    if ($running) {
        Write-Host "  ✅ " -ForegroundColor Green -NoNewline
        Write-Host "$name`t运行中" -NoNewline
        if ($detail) { Write-Host "  ($detail)" -ForegroundColor DarkGray } else { Write-Host "" }
    } else {
        Write-Host "  ❌ " -ForegroundColor Red -NoNewline
        Write-Host "$name`t未运行"
    }
}

function Test-Port($port) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    return [bool]$conn
}

Write-Host ""
Write-Host "==== 服务运行状态 ====" -ForegroundColor Magenta
Write-Host ""

Write-Host "--- 基础服务 ---" -ForegroundColor Cyan
Write-Status "MySQL"      (Test-Port 3306) "端口 3306"
Write-Status "Redis"      (Test-Port 6379) "端口 6379"

Write-Host ""
Write-Host "--- 后端服务 ---" -ForegroundColor Cyan
$backendContainer = $false
$backendHttp = $false
try {
    $status = docker inspect -f "{{.State.Status}}" stray_backend 2>&1
    if ($status -eq "running") { $backendContainer = $true }
} catch {}
try {
    $null = Invoke-WebRequest -Uri "http://localhost:8080/doc.html" -UseBasicParsing -TimeoutSec 3 -ErrorAction Stop
    $backendHttp = $true
} catch {}
Write-Status "后端容器" $backendContainer "stray_backend"
Write-Status "后端 API"   $backendHttp "http://localhost:8080"

Write-Host ""
Write-Host "--- 前端服务 ---" -ForegroundColor Cyan
Write-Status "H5 移动端"  (Test-Port 5173) "端口 5173"
Write-Status "PC 用户端"  (Test-Port 5174) "端口 5174"
Write-Status "管理后台"   (Test-Port 5175) "端口 5175"

Write-Host ""
Write-Host "--- Docker 容器 ---" -ForegroundColor Cyan
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}" 2>&1

Write-Host ""
Write-Host "  启动：.\start-docker.ps1" -ForegroundColor DarkGray
Write-Host "  停止：.\stop-docker.ps1"  -ForegroundColor DarkGray
Write-Host ""
