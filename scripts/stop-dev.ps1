$ErrorActionPreference = 'SilentlyContinue'
$root = Split-Path -Parent $PSScriptRoot
$devDir = Join-Path $root '.dev'

function Stop-ByPidFile([string]$File, [string]$Name) {
    $path = Join-Path $devDir $File
    if (-not (Test-Path $path)) {
        Write-Host "$Name 未记录 PID，跳过" -ForegroundColor DarkGray
        return
    }
    $pidValue = (Get-Content $path -ErrorAction SilentlyContinue | Select-Object -First 1)
    if (-not $pidValue) {
        Remove-Item $path -Force
        return
    }
    $proc = Get-Process -Id $pidValue -ErrorAction SilentlyContinue
    if ($proc) {
        Write-Host "停止 $Name (PID $pidValue)..." -ForegroundColor Yellow
        if ($Name -eq '前端') {
            & taskkill.exe /PID $pidValue /T /F | Out-Null
        } else {
            Stop-Process -Id $pidValue -Force
        }
    } else {
        Write-Host "$Name 进程不存在，清理 PID 文件" -ForegroundColor DarkGray
    }
    Remove-Item $path -Force
}

Write-Host '=== 绿循 CYCLE 开发环境停止 ===' -ForegroundColor Green
Stop-ByPidFile 'frontend.pid' '前端'
Stop-ByPidFile 'backend.pid' '后端'
Stop-ByPidFile 'mysql.pid' 'MySQL(3307)'
Write-Host '完成。系统已有 3306 MySQL 服务与 6379 Redis 不会被改动。' -ForegroundColor Green
