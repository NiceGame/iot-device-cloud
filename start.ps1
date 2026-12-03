#requires -Version 5.1
<#
  设备云 Demo 一键启动（Windows）
  用法：
    .\start.bat                 正常启动，自动打开浏览器
    .\start.bat -NoBrowser      启动但不打开浏览器
    .\start.bat -Rebuild        强制重新构建后端
    .\start.bat -SmokeTest      启动并自检后自动退出（用于验证环境）
#>
[CmdletBinding()]
param(
  [switch]$NoBrowser,
  [switch]$Rebuild,
  [switch]$SmokeTest
)

$ErrorActionPreference = 'Stop'
$root     = $PSScriptRoot
$backend  = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'
$logs     = Join-Path $root 'logs'
$jar      = Join-Path $backend 'target\iot-device-cloud-1.0.0.jar'
$started  = New-Object System.Collections.ArrayList

New-Item -ItemType Directory -Force -Path $logs | Out-Null

function Test-Port([int]$Port) {
  try {
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction Stop)
  } catch {
    return $false
  }
}

function Wait-Http([string]$Url, [int]$TimeoutSeconds) {
  $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
  while ((Get-Date) -lt $deadline) {
    try {
      $r = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 2
      if ($r.StatusCode -ge 200 -and $r.StatusCode -lt 500) { return $true }
    } catch { }
    Start-Sleep -Milliseconds 700
  }
  return $false
}

function Show-Tail([string]$Path, [string]$Label) {
  if (Test-Path $Path) {
    Write-Host "`n--- $Label (最后 20 行) ---" -ForegroundColor DarkYellow
    Get-Content $Path -Tail 20 | ForEach-Object { Write-Host $_ }
  }
}

function Get-JavaMajor {
  $line = (& cmd /c 'java -version 2>&1' | Select-Object -First 1)
  if ($line -match 'version "1\.(\d+)') { return [int]$Matches[1] }
  if ($line -match 'version "(\d+)')   { return [int]$Matches[1] }
  return 0
}

function Stop-Started {
  foreach ($p in $started) {
    try {
      if (-not $p.HasExited) {
        & taskkill.exe /PID $p.Id /T /F 2>$null | Out-Null
      }
    } catch { }
  }
}

Write-Host ""
Write-Host "  设备云 Demo · 一键启动" -ForegroundColor Cyan
Write-Host "  ----------------------------------------" -ForegroundColor DarkGray

# ---------- 1. 环境检查 ----------
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
  Write-Host "缺少 Java。请安装 JDK 17 并配置 JAVA_HOME。" -ForegroundColor Red
  exit 1
}
$javaMajor = Get-JavaMajor
if ($javaMajor -lt 17) {
  Write-Host "Java 版本过低（当前 $javaMajor），需要 17+。" -ForegroundColor Red
  exit 1
}
if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
  Write-Host "缺少 Node.js。请安装 Node 18+。" -ForegroundColor Red
  exit 1
}
if (-not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
  Write-Host "缺少 npm。请重新安装 Node.js。" -ForegroundColor Red
  exit 1
}
Write-Host "  Java $javaMajor / Node $(& node -v)  OK" -ForegroundColor DarkGray

# ---------- 2. 构建后端 ----------
$needBuild = $Rebuild -or (-not (Test-Path $jar))
if (-not $needBuild) {
  $jarTime = (Get-Item $jar).LastWriteTimeUtc
  $pomTime = (Get-Item (Join-Path $backend 'pom.xml')).LastWriteTimeUtc
  $newestSrc = Get-ChildItem (Join-Path $backend 'src') -Recurse -File |
    Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1
  if ($pomTime -gt $jarTime -or ($newestSrc -and $newestSrc.LastWriteTimeUtc -gt $jarTime)) {
    $needBuild = $true
  }
}

if ($needBuild) {
  if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host "需要构建后端，但未找到 Maven。请安装 Maven 3.8+。" -ForegroundColor Red
    exit 1
  }
  Write-Host "  [1/3] 构建后端（首次约 30-60 秒）..." -ForegroundColor Yellow
  Push-Location $backend
  try {
    $oldEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & mvn -q -DskipTests package
    $buildCode = $LASTEXITCODE
    $ErrorActionPreference = $oldEap
    if ($buildCode -ne 0) { throw "Maven 构建失败" }
  } finally {
    Pop-Location
  }
  Write-Host "  后端构建完成" -ForegroundColor DarkGray
} else {
  Write-Host "  [1/3] 使用已有 jar，跳过构建" -ForegroundColor DarkGray
}

# ---------- 3. 启动后端 ----------
$backLog = Join-Path $logs 'backend.log'
$backErr = Join-Path $logs 'backend.err.log'
if (Test-Port 8080) {
  Write-Host "  [2/3] 8080 已有服务，直接复用" -ForegroundColor DarkGray
} else {
  Write-Host "  [2/3] 启动后端..." -ForegroundColor Yellow
  $bp = Start-Process -FilePath 'java' `
    -ArgumentList @('-jar', ('"{0}"' -f $jar)) `
    -WorkingDirectory $backend `
    -RedirectStandardOutput $backLog `
    -RedirectStandardError $backErr `
    -PassThru -WindowStyle Hidden
  [void]$started.Add($bp)
}

# ---------- 4. 启动前端 ----------
$frontLog = Join-Path $logs 'frontend.log'
$frontErr = Join-Path $logs 'frontend.err.log'
if (Test-Port 5173) {
  Write-Host "  [3/3] 5173 已有服务，直接复用" -ForegroundColor DarkGray
} else {
  if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Write-Host "  [3/3] 安装前端依赖（首次约 1 分钟）..." -ForegroundColor Yellow
    Push-Location $frontend
    try {
      & cmd /c "npm.cmd install --no-audit --no-fund"
      if ($LASTEXITCODE -ne 0) { throw "npm install 失败" }
    } finally {
      Pop-Location
    }
  } else {
    Write-Host "  [3/3] 启动前端..." -ForegroundColor Yellow
  }
  $fp = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList '/c "npm.cmd run dev"' `
    -WorkingDirectory $frontend `
    -RedirectStandardOutput $frontLog `
    -RedirectStandardError $frontErr `
    -PassThru -WindowStyle Hidden
  [void]$started.Add($fp)
}

# ---------- 5. 等待就绪 ----------
try {
  Write-Host "  等待后端就绪..." -ForegroundColor DarkGray
  if (-not (Wait-Http 'http://localhost:8080/api/stats' 180)) {
    Show-Tail $backLog 'backend.log'
    Show-Tail $backErr 'backend.err.log'
    throw "后端 180 秒内未就绪"
  }
  Write-Host "  等待前端就绪..." -ForegroundColor DarkGray
  if (-not (Wait-Http 'http://localhost:5173' 120)) {
    Show-Tail $frontLog 'frontend.log'
    Show-Tail $frontErr 'frontend.err.log'
    throw "前端 120 秒内未就绪"
  }

  Write-Host ""
  Write-Host "  启动成功" -ForegroundColor Green
  Write-Host "  前端  http://localhost:5173" -ForegroundColor White
  Write-Host "  后端  http://localhost:8080/api/stats" -ForegroundColor White
  Write-Host "  日志  $logs" -ForegroundColor DarkGray
  Write-Host "  按 Ctrl+C 停止" -ForegroundColor DarkGray
  Write-Host ""

  if ($SmokeTest) {
    Write-Host "  SMOKE TEST OK" -ForegroundColor Green
    return
  }

  if (-not $NoBrowser) {
    Start-Process 'http://localhost:5173' | Out-Null
  }

  while ($true) {
    Start-Sleep -Seconds 1
    foreach ($p in $started) {
      $p.Refresh()
      if ($p.HasExited) {
        Show-Tail $backLog 'backend.log'
        Show-Tail $frontLog 'frontend.log'
        throw "有服务意外退出，请查看上方日志"
      }
    }
  }
} finally {
  Stop-Started
  Write-Host "  已停止本次启动的服务" -ForegroundColor DarkGray
}
