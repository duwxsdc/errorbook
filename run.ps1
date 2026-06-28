<#
.SYNOPSIS
    小学AI错题系统 - 前后端一键部署运行脚本
.DESCRIPTION
    后端：JDK21 --enable-preview + SpringBoot（java -jar）
    前端：Vue3 + Vite dev server（端口5173，代理/api与/file到8080）
.EXAMPLE
    .\run.ps1              首次或代码未变更时直接启动前后端
    .\run.ps1 -Build       强制重新编译打包后端后启动
    .\run.ps1 -Install     强制重新安装前端依赖后启动
    .\run.ps1 -Stop        停止前后端所有服务
    .\run.ps1 -Build -Install  重新打包+重装依赖+启动
#>
param(
    [switch]$Build,
    [switch]$Install,
    [switch]$Stop
)

$ErrorActionPreference = 'Stop'

# ============ 路径与端口配置 ============
$RootDir       = $PSScriptRoot
$BackendDir    = Join-Path $RootDir 'errorbook-backend'
$FrontendDir   = Join-Path $RootDir 'errorbook-frontend'
$JarPath       = Join-Path $BackendDir 'target\errorbook-backend-1.0.0.jar'
$BackendPort   = 8080
$FrontendPort  = 5173
$BackendLog    = Join-Path $RootDir 'logs\backend.log'
$FrontendLog   = Join-Path $RootDir 'logs\frontend.log'
$LogDir        = Join-Path $RootDir 'logs'

# ============ 辅助函数 ============
function Write-Step($msg) { Write-Host "`n[*] $msg" -ForegroundColor Cyan }
function Write-Ok($msg)   { Write-Host "[OK] $msg" -ForegroundColor Green }
function Write-Warn2($msg){ Write-Host "[!]  $msg" -ForegroundColor Yellow }
function Write-Err($msg)  { Write-Host "[X]  $msg" -ForegroundColor Red }

function Stop-PortProcess($port) {
    $procs = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue |
             Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($procId in $procs) {
        try { Stop-Process -Id $procId -Force -ErrorAction Stop; Write-Host "    已终止端口 $port 进程 PID=$procId" } catch {}
    }
}

function Wait-PortReady($port, $timeoutSec, $name) {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    while ($sw.ElapsedMilliseconds -lt ($timeoutSec * 1000)) {
        $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        if ($conn) { Write-Ok "$name 端口 $port 已就绪 ($([int]($sw.ElapsedMilliseconds/1000))s)"; return $true }
        Start-Sleep -Milliseconds 800
        Write-Host "    等待 $name 启动... $([int]($sw.ElapsedMilliseconds/1000))s"
    }
    Write-Err "$name 启动超时（${timeoutSec}s）"
    return $false
}

# ============ 停止模式 ============
if ($Stop) {
    Write-Step '停止前后端所有服务'
    Stop-PortProcess $BackendPort
    Stop-PortProcess $FrontendPort
    Write-Ok '所有服务已停止'
    return
}

# ============ 环境检查 ============
Write-Step '环境检查'

# Java（java -version 输出到 stderr，需用 cmd /c 避免被 ErrorActionPreference 拦截）
$javaExe = (Get-Command java -ErrorAction SilentlyContinue)
if (-not $javaExe) { Write-Err '未找到 java，请确保 JDK21 已安装并配置 PATH'; exit 1 }
$javaVer = (cmd /c "java -version 2>&1" | Select-Object -First 1)
if ($javaVer -notmatch '"21') { Write-Err "需要 JDK21，当前: $javaVer"; exit 1 }
Write-Ok "Java: $javaVer"

# Maven
$mvnExe = (Get-Command mvn -ErrorAction SilentlyContinue)
if (-not $mvnExe) { Write-Err '未找到 mvn，请确保 Maven 已安装并配置 PATH'; exit 1 }
$mvnVer = (cmd /c "mvn -v 2>&1" | Select-Object -First 1)
Write-Ok "Maven: $mvnVer"

# Node
$nodeExe = (Get-Command node -ErrorAction SilentlyContinue)
if (-not $nodeExe) { Write-Err '未找到 node，请确保 Node.js 已安装（建议18+）'; exit 1 }
Write-Ok "Node: $(node -v)"

# npm
$npmExe = (Get-Command npm -ErrorAction SilentlyContinue)
if (-not $npmExe) { Write-Err '未找到 npm'; exit 1 }
Write-Ok "npm: $(npm -v)"

# ============ 清理旧进程 ============
Write-Step '清理端口占用（8080 / 5173）'
Stop-PortProcess $BackendPort
Stop-PortProcess $FrontendPort
Start-Sleep -Seconds 1
Write-Ok '端口已清理'

# 创建日志目录
if (-not (Test-Path $LogDir)) { New-Item -ItemType Directory -Path $LogDir -Force | Out-Null }

# ============ 后端打包（按需）============
$needBuild = $Build -or (-not (Test-Path $JarPath))
if ($needBuild) {
    Write-Step '编译打包后端（mvn -o package -DskipTests）'
    $buildLog = Join-Path $LogDir 'backend-build.log'
    Push-Location $BackendDir
    try {
        # 优先离线模式，失败则联网
        mvn -o package -DskipTests 2>&1 | Tee-Object -FilePath $buildLog | Out-Null
        if ($LASTEXITCODE -ne 0) {
            Write-Warn2 '离线打包失败，尝试联网打包...'
            mvn package -DskipTests 2>&1 | Tee-Object -FilePath $buildLog | Out-Null
        }
        if ($LASTEXITCODE -ne 0) { Write-Err "后端打包失败，详见 $buildLog"; exit 1 }
        Write-Ok '后端打包成功'
    } finally { Pop-Location }
} else {
    Write-Ok '后端 jar 已存在，跳过打包（使用 -Build 强制重新打包）'
}

if (-not (Test-Path $JarPath)) { Write-Err "jar 不存在: $JarPath"; exit 1 }

# ============ 前端依赖（按需）============
$needInstall = $Install -or (-not (Test-Path (Join-Path $FrontendDir 'node_modules')))
if ($needInstall) {
    Write-Step '安装前端依赖（npm install）'
    $installLog = Join-Path $LogDir 'frontend-install.log'
    Push-Location $FrontendDir
    try {
        npm install 2>&1 | Tee-Object -FilePath $installLog | Out-Null
        if ($LASTEXITCODE -ne 0) { Write-Err "前端依赖安装失败，详见 $installLog"; exit 1 }
        Write-Ok '前端依赖安装完成'
    } finally { Pop-Location }
} else {
    Write-Ok '前端 node_modules 已存在，跳过安装（使用 -Install 强制重装）'
}

# ============ 启动后端 ============
Write-Step '启动后端服务（端口 8080）'
# 用 cmd /c 启动，stdout+stderr 合并重定向到单一日志文件，脚本退出后进程仍独立运行
$backendCmd = "java --enable-preview -jar `"$JarPath`" --spring.profiles.active=dev > `"$BackendLog`" 2>&1"
$backendProc = Start-Process -FilePath 'cmd.exe' -ArgumentList "/c", $backendCmd `
    -WorkingDirectory $BackendDir -WindowStyle Hidden -PassThru
Write-Ok "后端进程已启动（PID=$($backendProc.Id)）"

# 等待后端就绪（最多60秒）
$ready = Wait-PortReady $BackendPort 60 '后端'
if (-not $ready) {
    Write-Err '后端启动失败，最近日志：'
    if (Test-Path $BackendLog) { Get-Content $BackendLog -Tail 30 | ForEach-Object { Write-Host "    $_" } }
    exit 1
}

# ============ 启动前端 ============
Write-Step '启动前端服务（端口 5173）'
$frontendCmd = "npm run dev > `"$FrontendLog`" 2>&1"
$frontendProc = Start-Process -FilePath 'cmd.exe' -ArgumentList "/c", $frontendCmd `
    -WorkingDirectory $FrontendDir -WindowStyle Hidden -PassThru
Write-Ok "前端进程已启动（PID=$($frontendProc.Id)）"

# 等待前端就绪（最多30秒）
$ready = Wait-PortReady $FrontendPort 30 '前端'
if (-not $ready) {
    Write-Warn2 '前端启动较慢，请稍后手动访问 http://localhost:5173'
    if (Test-Path $FrontendLog) { Get-Content $FrontendLog -Tail 15 | ForEach-Object { Write-Host "    $_" } }
}

# ============ 输出访问地址 ============
Write-Host "`n========================================" -ForegroundColor Green
Write-Host "  小学AI错题系统 已启动" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host "  前端访问:  http://localhost:5173" -ForegroundColor White
Write-Host "  后端API:   http://localhost:8080/api/v1" -ForegroundColor White
Write-Host "  后端日志:  $BackendLog" -ForegroundColor Gray
Write-Host "  前端日志:  $FrontendLog" -ForegroundColor Gray
Write-Host "----------------------------------------" -ForegroundColor Green
Write-Host "  停止服务:  .\run.ps1 -Stop" -ForegroundColor Yellow
Write-Host "  重新打包:  .\run.ps1 -Build" -ForegroundColor Yellow
Write-Host "  重装依赖:  .\run.ps1 -Install" -ForegroundColor Yellow
Write-Host "========================================`n" -ForegroundColor Green
