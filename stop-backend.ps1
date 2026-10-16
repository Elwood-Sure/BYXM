# 停止后端服务（按 8080 端口找进程）
$conn = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($conn) {
    $pidNum = $conn.OwningProcess
    Stop-Process -Id $pidNum -Force
    Write-Host "[OK] 后端已停止 (PID: $pidNum)" -ForegroundColor Green
} else {
    Write-Host "后端未在运行"
}
