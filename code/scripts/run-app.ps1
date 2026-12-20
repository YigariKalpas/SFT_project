# 递点 · 本地启动应用（供 Visual Studio 2026 Open Folder 任务调用）
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/run-app.ps1 [-Profile h2|mysql] [-NoBuild]
param(
  [ValidateSet('h2', 'mysql')][string]$Profile = 'h2',
  [switch]$NoBuild
)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$codeDir = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$jar = Join-Path $codeDir 'target\didian-0.1.0.jar'

if (-not $NoBuild -or -not (Test-Path -LiteralPath $jar)) {
  & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $codeDir 'scripts\mvn.ps1') package
  if ($LASTEXITCODE -ne 0) { Write-Output '[FAIL] Maven package 失败'; exit $LASTEXITCODE }
}
if (-not (Test-Path -LiteralPath $jar)) { Write-Output "[FAIL] 未找到 jar：$jar"; exit 1 }

function Find-JavaExe {
  $cands = @()
  if ($env:JAVA_HOME) { $cands += (Join-Path $env:JAVA_HOME 'bin\java.exe') }
  foreach ($d in @("$env:USERPROFILE\.jdks", "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium")) {
    if (Test-Path -LiteralPath $d) {
      Get-ChildItem -LiteralPath $d -Directory -ErrorAction SilentlyContinue | ForEach-Object {
        $cands += (Join-Path $_.FullName 'bin\java.exe')
      }
    }
  }
  foreach ($exe in $cands) { if (Test-Path -LiteralPath $exe) { return $exe } }
  return $null
}
$java = Find-JavaExe
if (-not $java) { Write-Output '[FAIL] 未找到 java.exe（请检查 JAVA_HOME / PATH）'; exit 1 }

if ($Profile -eq 'h2') { $env:SPRING_PROFILES_ACTIVE = 'h2' }
else { Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue }
Write-Output ("[info] DiDian 启动（profile={0}）；http://127.0.0.1:8080（Ctrl+C 停止）" -f $Profile)
& $java -jar $jar
exit $LASTEXITCODE
