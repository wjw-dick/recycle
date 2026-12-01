param(
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$devDir = Join-Path $root '.dev'
$logsDir = Join-Path $devDir 'logs'
$mysqlBin = 'D:\BtSoft\mysql\MySQL8.0\bin\mysqld.exe'
$mysqlData = Join-Path $devDir 'mysql-data'
$javaHome = 'D:\Java\jdk-17.0.21.1+2'
$maven = 'D:\soft\apache-maven-3.8.8\bin\mvn.cmd'
$jar = Join-Path $root 'server\target\cycle-server-1.0.0.jar'
$webDir = Join-Path $root 'web'

New-Item -ItemType Directory -Force -Path $devDir, $logsDir, (Join-Path $devDir 'uploads') | Out-Null

$envFile = Join-Path $devDir 'dev.env.ps1'
if (Test-Path $envFile) { . $envFile }

function Test-Port([int]$Port) {
    return [bool](Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
}

function Wait-Port([int]$Port, [int]$TimeoutSeconds, [string]$Name) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-Port $Port) { return }
        Start-Sleep -Seconds 1
    }
    throw "$Name 启动超时（端口 $Port 未监听），请查看 $logsDir 下的日志"
}

function Wait-Http([string]$Url, [int]$TimeoutSeconds, [string]$Name) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3
            if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 500) { return }
        } catch {
        }
        Start-Sleep -Seconds 2
    }
    throw "$Name 健康检查失败：$Url，请查看 $logsDir 下的日志"
}

Write-Host '=== 绿循 CYCLE 开发环境启动 ===' -ForegroundColor Green

# 1. MySQL（独立实例 3307，不影响系统已有 3306 服务）
if (Test-Port 3307) {
    Write-Host '[1/3] MySQL 3307 已在运行，跳过' -ForegroundColor DarkGray
} else {
    if (-not (Test-Path (Join-Path $mysqlData 'mysql'))) {
        Write-Host '[1/3] 初始化独立 MySQL 数据目录...' -ForegroundColor Cyan
        & $mysqlBin --no-defaults --initialize-insecure --basedir='D:/BtSoft/mysql/MySQL8.0' --datadir=$mysqlData *> (Join-Path $logsDir 'mysql-init.log')
        if ($LASTEXITCODE -ne 0) { throw "MySQL 初始化失败，见 $logsDir\mysql-init.log" }
    }
    Write-Host '[1/3] 启动 MySQL (3307)...' -ForegroundColor Cyan
    $mysqlArgs = @(
        '--no-defaults',
        '--basedir=D:/BtSoft/mysql/MySQL8.0',
        "--datadir=$mysqlData",
        '--port=3307',
        '--bind-address=127.0.0.1',
        '--character-set-server=utf8mb4',
        '--collation-server=utf8mb4_0900_ai_ci',
        '--default-time-zone=+08:00',
        '--mysqlx=0'
    )
    $p = Start-Process -FilePath $mysqlBin -ArgumentList $mysqlArgs -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $logsDir 'mysql.out.log') `
        -RedirectStandardError (Join-Path $logsDir 'mysql.err.log')
    Set-Content -Path (Join-Path $devDir 'mysql.pid') -Value $p.Id
    Wait-Port 3307 40 'MySQL'
    & 'D:/BtSoft/mysql/MySQL8.0/bin/mysql.exe' --host=127.0.0.1 --port=3307 --user=root -e "CREATE DATABASE IF NOT EXISTS cycle_saas DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci; CREATE USER IF NOT EXISTS 'cycle'@'%' IDENTIFIED BY 'Cycle@2026'; GRANT ALL PRIVILEGES ON cycle_saas.* TO 'cycle'@'%'; FLUSH PRIVILEGES;" *> (Join-Path $logsDir 'mysql-setup.log')
    Write-Host '      MySQL 就绪' -ForegroundColor Green
}

# 2. 后端（Spring Boot 3 / Java 17）
if (Test-Port 8080) {
    Write-Host '[2/3] 后端 8080 已在运行，跳过' -ForegroundColor DarkGray
} else {
    if (-not (Test-Path $jar) -and -not $SkipBuild) {
        Write-Host '[2/3] 首次启动，构建后端 jar...' -ForegroundColor Cyan
        $env:JAVA_HOME = $javaHome
        $env:Path = "$javaHome\bin;$env:Path"
        Push-Location (Join-Path $root 'server')
        try {
            & $maven -q -DskipTests package
            if ($LASTEXITCODE -ne 0) { throw '后端 Maven 构建失败' }
        } finally {
            Pop-Location
        }
    }
    if (-not (Test-Path $jar)) { throw "后端 jar 不存在：$jar，请先执行 mvn package" }
    Write-Host '[2/3] 启动后端 (8080)...' -ForegroundColor Cyan
    $p = Start-Process -FilePath (Join-Path $javaHome 'bin\java.exe') -ArgumentList @('-jar', $jar) `
        -WorkingDirectory (Join-Path $root 'server') -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $logsDir 'backend.out.log') `
        -RedirectStandardError (Join-Path $logsDir 'backend.err.log')
    Set-Content -Path (Join-Path $devDir 'backend.pid') -Value $p.Id
    Wait-Http 'http://127.0.0.1:8080/api/public/health' 90 '后端'
    Write-Host '      后端就绪' -ForegroundColor Green
}

# 3. 前端（Vite）
if (Test-Port 5173) {
    Write-Host '[3/3] 前端 5173 已在运行，跳过' -ForegroundColor DarkGray
} else {
    Write-Host '[3/3] 启动前端 (5173)...' -ForegroundColor Cyan
    $npm = (Get-Command npm.cmd -ErrorAction SilentlyContinue).Source
    if (-not $npm) { $npm = (Get-Command npm -ErrorAction SilentlyContinue).Source }
    if (-not $npm) { throw '未找到 npm，请先安装 Node.js' }
    $p = Start-Process -FilePath 'cmd.exe' -ArgumentList @('/c', "`"$npm`" run dev") `
        -WorkingDirectory $webDir -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $logsDir 'frontend.out.log') `
        -RedirectStandardError (Join-Path $logsDir 'frontend.err.log')
    Set-Content -Path (Join-Path $devDir 'frontend.pid') -Value $p.Id
    Wait-Http 'http://127.0.0.1:5173' 60 '前端'
    Write-Host '      前端就绪' -ForegroundColor Green
}

Write-Host ''
Write-Host '=== 启动完成 ===' -ForegroundColor Green
Write-Host "品牌官网   http://localhost:5173/site"
Write-Host "统一入口   http://localhost:5173/login"
Write-Host "后端健康   http://localhost:8080/api/public/health"
Write-Host ''
Write-Host '演示账号：'
Write-Host '  平台运营端  admin / Admin@123'
Write-Host '  租户后台    tadmin / Admin@123  · 企业编码 LX202601'
Write-Host ''
Write-Host '日志目录：' $logsDir
