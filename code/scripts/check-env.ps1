# 递点 · 环境自查脚本（I-00）
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-env.ps1 [-Json]
# 说明： 会自动探测非 PATH 中的 JDK / Maven（如 ~/.jdks、~/.maven、GitHub Desktop 自带 git）
# 输出： 每条检查项 PASS/FAIL；末尾给出 SELF-CHECK: PASS / FAIL（-Json 时仅输出 JSON，不退出非零）
param([switch]$Json)
$ErrorActionPreference = 'SilentlyContinue'

if ($Json) { [Console]::OutputEncoding = [Text.Encoding]::UTF8 }

$script:rows = @()
function Add-Item([string]$name, [bool]$ok, [string]$detail) {
  $script:rows += [pscustomobject]@{ Item = $name; Ok = $ok; Detail = $detail }
}

function Get-JdkVersion([string]$exe) {
  # 先读 JDK release 文件（不依赖 stderr 捕获），再退回 java -version
  $homeDir = Split-Path -Parent (Split-Path -Parent $exe)
  $rel = Join-Path $homeDir 'release'
  if (Test-Path -LiteralPath $rel) {
    $txt = Get-Content -Raw -LiteralPath $rel -ErrorAction SilentlyContinue
    if ($txt -match 'JAVA_VERSION="(\d+)') { return [int]$Matches[1] }
  }
  $out = (& cmd /c "`"$exe`" -version 2>&1" | Out-String)
  if ($out -match 'version "(\d+)') { return [int]$Matches[1] }
  return 0
}

function Find-Jdk {
  $cands = @()
  if ($env:JAVA_HOME) { $cands += (Join-Path $env:JAVA_HOME 'bin\java.exe') }
  $globDirs = @(
    "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft",
    "$env:ProgramFiles\Zulu", "$env:ProgramFiles\AdoptOpenJDK", "$env:ProgramFiles\BellSoft",
    "$env:USERPROFILE\.jdks", "$env:LOCALAPPDATA\Programs\Eclipse Adoptium"
  )
  foreach ($d in $globDirs) {
    if (Test-Path -LiteralPath $d) {
      Get-ChildItem -LiteralPath $d -Directory -ErrorAction SilentlyContinue | ForEach-Object {
        $cands += (Join-Path $_.FullName 'bin\java.exe')
      }
    }
  }
  $onPath = Get-Command java -ErrorAction SilentlyContinue
  if ($onPath) { $cands += $onPath.Source }

  $best = $null; $bestVer = 0; $bestRank = -1; $bestOut = ''
  foreach ($exe in $cands) {
    if (-not (Test-Path -LiteralPath $exe)) { continue }
    $homeDir = Split-Path -Parent (Split-Path -Parent $exe)
    if (-not (Test-Path -LiteralPath (Join-Path $homeDir 'bin\javac.exe'))) { continue }  # 只要 JDK，排除 JRE/java 垫片
    $ver = Get-JdkVersion $exe
    if ($ver -ge 17) {
      $rank = if ($ver -eq 17 -or $ver -eq 21) { 100 + $ver } else { $ver }
      if ($rank -gt $bestRank) {
        $best = $exe; $bestVer = $ver; $bestRank = $rank; $bestOut = "Java $ver"
      }
    }
  }
  return [pscustomobject]@{ Exe = $best; Version = $bestVer; Detail = $bestOut }
}

function Find-Mvn {
  $onPath = Get-Command mvn -ErrorAction SilentlyContinue
  if ($onPath) { return [pscustomobject]@{ Cmd = $onPath.Source } }
  $cands = @()
  foreach ($pattern in @(
      "$env:USERPROFILE\.maven\*\bin\mvn.cmd",
      "$env:USERPROFILE\.m2\wrapper\dists\*\*\bin\mvn.cmd",
      "$env:ProgramFiles\Apache\maven*\bin\mvn.cmd",
      "C:\apache-maven*\bin\mvn.cmd",
      "$env:ProgramData\chocolatey\bin\mvn.cmd",
      "$env:USERPROFILE\scoop\apps\maven\current\bin\mvn.cmd")) {
    $cands += @(Get-Item -Path $pattern -ErrorAction SilentlyContinue)
  }
  $cands = @($cands | Where-Object { $_ -ne $null } | Sort-Object FullName -Descending)
  if ($cands.Count -gt 0) { return [pscustomobject]@{ Cmd = $cands[0].FullName } }
  return $null
}

# 1) JDK 17+
$jdk = Find-Jdk
$jdkDetail = if ($jdk.Exe) { "Java $($jdk.Version) @ $($jdk.Exe)" } else { '未找到 JDK 17+；请安装 Temurin 17/21 并设置 JAVA_HOME' }
Add-Item 'JDK >= 17' ([bool]$jdk.Exe) $jdkDetail

# 2) Maven
$mvn = Find-Mvn
$mvnDetail = '未找到 mvn（请安装 Maven 3.9+ 或提供 mvnw）'
if ($mvn) { $mvnDetail = "mvn @ $($mvn.Cmd)" }
Add-Item 'Maven 可用' ([bool]$mvn) $mvnDetail

# 3) Node 18+（前端）
$nodeV = (& node -v 2>$null)
$nodeMajor = 0
if ($nodeV -match '^v(\d+)') { $nodeMajor = [int]$Matches[1] }
Add-Item 'Node >= 18（前端）' ($nodeMajor -ge 18) $(if ($nodeV) { $nodeV } else { '未找到 node' })

# 4) Git
$gitCmd = Get-Command git -ErrorAction SilentlyContinue
if (-not $gitCmd) {
  $gd = Get-ChildItem "$env:LOCALAPPDATA\GitHubDesktop\app-*\resources\app\git\cmd\git.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
  if ($gd) { $gitCmd = $gd }
}
$gitDetail = '未找到 git（请使用 GitHub Desktop 自带 git 或安装 Git for Windows）'
if ($gitCmd) {
  $gitExe = if ($gitCmd.Source) { $gitCmd.Source } else { $gitCmd.FullName }
  $gitDetail = (& $gitExe --version 2>&1) + " @ $gitExe"
}
Add-Item 'Git 可用' ([bool]$gitCmd) $gitDetail

# 5) 数据库：MySQL 8 可选，H2 模式随应用自带
$mysqlCmd = Get-Command mysql -ErrorAction SilentlyContinue
$portOpen = $false
try { $portOpen = [bool](New-Object System.Net.Sockets.TcpClient).ConnectAsync('127.0.0.1', 3306).Wait(300) } catch { }
Add-Item '数据库（MySQL 8 可选 / H2 自带）' $true $(if ($mysqlCmd -or $portOpen) { 'MySQL 可用；亦可使用 h2 profile 免装数据库' } else { '未检测到 MySQL；使用 h2 profile 免装数据库即可自查（生产用 MySQL 8）' })

# 6) 端口 8080 空闲
$busy = $false
try { $busy = [bool](New-Object System.Net.Sockets.TcpClient).ConnectAsync('127.0.0.1', 8080).Wait(300) } catch { }
Add-Item '8080 端口空闲' (-not $busy) $(if ($busy) { '8080 已被占用，改 server.port' } else { 'free' })

if ($Json) {
  $rows | ConvertTo-Json -Depth 3
} else {
  $rows | Format-Table -AutoSize | Out-String | Write-Output
  $fail = @($rows | Where-Object { -not $_.Ok }).Count
  if ($fail -eq 0) { Write-Output 'SELF-CHECK: PASS（满足构建与运行最低环境）' }
  else { Write-Output ("SELF-CHECK: FAIL（{0} 项未通过，见上表）" -f $fail) }
  exit $(if ($fail -eq 0) { 0 } else { 1 })
}
