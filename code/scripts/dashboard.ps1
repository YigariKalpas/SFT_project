# 递点 · 协作看板刷新脚本（A 端）
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/dashboard.ps1
#       powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/dashboard.ps1 -Offline
param([switch]$Offline)
$ErrorActionPreference = 'Continue'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$shellDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$codeDir = Split-Path -Parent $shellDir
$script = Join-Path $shellDir 'dashboard.mjs'

if (-not $Offline -and -not $env:GITHUB_TOKEN -and -not $env:GH_TOKEN) {
  $gd = Get-ChildItem "$env:LOCALAPPDATA\GitHubDesktop\app-*\resources\app\git\cmd\git.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
  if ($gd) {
    $gitRoot = Split-Path -Parent (Split-Path -Parent $gd.FullName)
    $env:Path = "$gitRoot\mingw64\bin;$gitRoot\cmd;$env:Path"
    $env:GIT_TERMINAL_PROMPT = '0'
    $in = "protocol=https`nhost=github.com`n`n"
    $out = $in | & $gd.FullName credential fill 2>$null
    $token = ((@($out) | Where-Object { $_ -like 'password=*' }) -replace '^password=', '')
    if ($token) { $env:GITHUB_TOKEN = $token }
  }
}

if ($Offline) {
  & node $script --offline
} else {
  & node $script
}
exit $LASTEXITCODE
