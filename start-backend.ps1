# ============================================================
# 后端独立启动脚本（不依赖 IDEA）
# 用法: .\start-backend.ps1
# ============================================================
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot

function Test-PortFast($port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $task = $client.ConnectAsync('127.0.0.1', $port)
        if ($task.Wait(500)) { return $client.Connected }
        return $false
    } catch { return $false } finally { $client.Close() }
}

Write-Host "========== BYXM 后端独立启动 ==========" -ForegroundColor Cyan

# 1. 检查 MySQL
if (-not (Test-PortFast 3306)) {
    Write-Host "[1/4] MySQL 未运行，尝试启动服务..." -ForegroundColor Yellow
    $svc = Get-Service | Where-Object { $_.Name -like '*mysql*' -and $_.Status -eq 'Stopped' } | Select-Object -First 1
    if ($svc) { Start-Service $svc.Name; Start-Sleep -Seconds 3 }
    if (-not (Test-PortFast 3306)) { Write-Host "      MySQL 启动失败，请手动启动后重试" -ForegroundColor Red; exit 1 }
}
Write-Host "[1/4] MySQL  (3306) 在线" -ForegroundColor Green

# 2. 检查 Redis
if (-not (Test-PortFast 6379)) {
    Write-Host "[2/4] Redis 未运行，正在启动..." -ForegroundColor Yellow
    if (Test-Path 'D:\Redis\redis-server.exe') {
        Start-Process -FilePath 'D:\Redis\redis-server.exe' -WindowStyle Hidden
        Start-Sleep -Seconds 2
    }
    if (-not (Test-PortFast 6379)) { Write-Host "      Redis 启动失败，请手动启动后重试" -ForegroundColor Red; exit 1 }
}
Write-Host "[2/4] Redis (6379) 在线" -ForegroundColor Green

# 3. 后端是否已运行
if (Test-PortFast 8080) {
    Write-Host "[3/4] 后端  (8080) 已在运行，无需重复启动" -ForegroundColor Green
    Write-Host "      API 文档: http://localhost:8080/doc.html"
    exit 0
}

# 4. 找后端 JAR（没有就构建）
$jar = Get-ChildItem "$root\backend\target\*.jar" -Exclude '*.original' -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $jar) {
    Write-Host "[3/4] 未找到 JAR，使用 Maven 构建..." -ForegroundColor Yellow
    $mvn = 'D:\jerry\apache-maven-3.9.11\bin\mvn.cmd'
    & $mvn -f "$root\backend\pom.xml" package '-DskipTests' -q
    $jar = Get-ChildItem "$root\backend\target\*.jar" -Exclude '*.original' | Select-Object -First 1
    if (-not $jar) { Write-Host "      构建失败，请检查 Maven 配置" -ForegroundColor Red; exit 1 }
}
Write-Host "[3/4] JAR 包: $($jar.Name)" -ForegroundColor Green

# Java（优先 JDK17，回退 PATH）
$java = 'D:\JDK\jbrsdk-17.0.14-windows-x64-b1367.22\bin\java.exe'
if (-not (Test-Path $java)) { $java = 'java' }

# 上传目录
New-Item -ItemType Directory -Force -Path "$root\uploads" | Out-Null

# 启动（独立窗口，日志实时可见，关闭窗口即停止）
Write-Host "[4/4] 启动后端..." -ForegroundColor Green
$cmd = @"
`$env:DB_USERNAME='root'
`$env:DB_PASSWORD='root123456'
`$env:JWT_SECRET='stray-animal-dev-jwt-secret-key-2024-very-long'
`$env:FILE_UPLOAD_PATH='D:/BYXM/uploads/'
Write-Host '按 Ctrl+C 停止后端' -ForegroundColor Yellow
& '$java' '-Dspring.profiles.active=dev' -jar '$($jar.FullName)'
"@
Start-Process powershell -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', $cmd

# 等待 8080 就绪
Write-Host "      等待服务就绪" -NoNewline
for ($i = 0; $i -lt 60; $i++) {
    Start-Sleep -Seconds 1
    Write-Host "." -NoNewline
    if (Test-PortFast 8080) {
        Write-Host ""
        Write-Host "[OK] 后端启动成功！" -ForegroundColor Green
        Write-Host "     API 文档: http://localhost:8080/doc.html"
        Write-Host "     日志在独立窗口中，关闭该窗口即停止后端"
        exit 0
    }
}
Write-Host ""
Write-Host "[FAIL] 60 秒内未检测到 8080 端口，请查看日志窗口中的报错" -ForegroundColor Red
exit 1
