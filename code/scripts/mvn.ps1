# 递点 · Maven 包装脚本（I-00）
# 作用： 自动探测 JDK 17+ 与 Maven（不要求已加入 PATH），并以统一环境执行 mvn。
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/mvn.ps1 test
#        powershell -NoProfile -ExecutionPolicy Bypass -File scripts/mvn.ps1 spring-boot:run -Dspring-boot.run.profiles=h2
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$MvnArgs)
$ErrorActionPreference = 'Continue'

function Find-JdkExe {
  $cands = @()
  if ($env:JAVA_HOME) { $cands += (Join-Path $env:JAVA_HOME 'bin\java.exe') }
  foreach ($d in @(
      "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft",
      "$env:ProgramFiles\Zulu", "$env:USERPROFILE\.jdks")) {
    if (Test-Path -LiteralPath $d) {
      Get-ChildItem -LiteralPath $d -Directory -ErrorAction SilentlyContinue | ForEach-Object {
        $cands += (Join-Path $_.FullName 'bin\java.exe')
      }
    }
  }
  $onPath = Get-Command java -ErrorAction SilentlyContinue
  if ($onPath) { $cands += $onPath.Source }
  $best = $null; $bestRank = -1
  foreach ($exe in $cands) {
    if (-not (Test-Path -LiteralPath $exe)) { continue }
    $homeDir = Split-Path -Parent (Split-Path -Parent $exe)
    if (-not (Test-Path -LiteralPath (Join-Path $homeDir 'bin\javac.exe'))) { continue }
    $ver = 0
    $rel = Join-Path $homeDir 'release'
    if (Test-Path -LiteralPath $rel) {
      $txt = Get-Content -Raw -LiteralPath $rel -ErrorAction SilentlyContinue
      if ($txt -match 'JAVA_VERSION="(\d+)') { $ver = [int]$Matches[1] }
    }
    if ($ver -eq 0) {
      $out = (& cmd /c "`"$exe`" -version 2>&1" | Out-String)
      if ($out -match 'version "(\d+)') { $ver = [int]$Matches[1] }
    }
    if ($ver -lt 17) { continue }
    $rank = if ($ver -eq 17 -or $ver -eq 21) { 100 + $ver } else { $ver }
    if ($rank -gt $bestRank) { $best = $exe; $bestRank = $rank }
  }
  return $best
}

function Find-MvnCmd {
  $onPath = Get-Command mvn -ErrorAction SilentlyContinue
  if ($onPath) { return $onPath.Source }
  $cands = @()
  foreach ($pattern in @(
      "$env:USERPROFILE\.maven\*\bin\mvn.cmd",
      "$env:USERPROFILE\.m2\wrapper\dists\*\*\bin\mvn.cmd",
      "$env:ProgramFiles\Apache\maven*\bin\mvn.cmd",
      "C:\apache-maven*\bin\mvn.cmd")) {
    $cands += @(Get-Item -Path $pattern -ErrorAction SilentlyContinue)
  }
  $cands = @($cands | Where-Object { $_ -ne $null } | Sort-Object FullName -Descending)
  if ($cands.Count -gt 0) { return $cands[0].FullName }
  return $null
}

$jdk = Find-JdkExe
if (-not $jdk) { Write-Error '未找到 JDK 17+，请安装 Temurin 17/21 并设置 JAVA_HOME'; exit 1 }
$mvnCmd = Find-MvnCmd
if (-not $mvnCmd) { Write-Error '未找到 Maven 3.9+，请安装 Maven 后重试'; exit 1 }

$env:JAVA_HOME = Split-Path -Parent (Split-Path -Parent $jdk)
$mvnDir = Split-Path -Parent $mvnCmd
$env:Path = "$env:JAVA_HOME\bin;$mvnDir;$env:Path"
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Write-Host "[wrap] JAVA_HOME=$env:JAVA_HOME"
Write-Host "[wrap] mvn=$mvnCmd"
# 允许在仓库任意目录调用：自动切到 code/（pom.xml 所在目录），结束后还原
$codeDir = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$pushed = $false
if (Test-Path -LiteralPath (Join-Path $codeDir 'pom.xml')) { Push-Location $codeDir; $pushed = $true }
& $mvnCmd @MvnArgs
$exitCode = $LASTEXITCODE
if ($pushed) { Pop-Location }
exit $exitCode
