# 递点 · 用 Visual Studio 2026 打开本项目（默认 Open Folder；-Solution 打开 DiDian.slnx）
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1 [-Solution] [-DryRun]
param(
  [switch]$Solution,
  [switch]$DryRun
)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$repo = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path))
$vswhere = Join-Path ${env:ProgramFiles(x86)} 'Microsoft Visual Studio\Installer\vswhere.exe'
$installPath = $null
if (Test-Path -LiteralPath $vswhere) {
  try {
    $installs = & $vswhere -all -products * -format json | ConvertFrom-Json
    $vs = @($installs | Where-Object { $_.displayName -match '2026' -and $_.installationPath } | Sort-Object installationVersion -Descending) | Select-Object -First 1
    if ($vs) { $installPath = $vs.installationPath }
  } catch { }
}
if (-not $installPath) {
  foreach ($cand in @('E:\VS2026', 'C:\Program Files\Microsoft Visual Studio\18', 'C:\Program Files\Microsoft Visual Studio\2026')) {
    if (Test-Path -LiteralPath (Join-Path $cand 'Common7\IDE\devenv.exe')) { $installPath = $cand; break }
  }
}
if (-not $installPath) { Write-Output '[FAIL] 未找到 Visual Studio 2026（可通过 vswhere 安装定位）'; exit 1 }
$devenv = Join-Path $installPath 'Common7\IDE\devenv.exe'
if (-not (Test-Path -LiteralPath $devenv)) { Write-Output "[FAIL] 未找到 devenv.exe：$devenv"; exit 1 }
$target = if ($Solution) { Join-Path $repo 'DiDian.slnx' } else { $repo }
if (-not (Test-Path -LiteralPath $target)) { Write-Output "[FAIL] 目标不存在：$target"; exit 1 }
Write-Output "VS2026 : $devenv"
Write-Output "Target : $target"
if ($DryRun) { exit 0 }
Start-Process -FilePath $devenv -ArgumentList @("`"$target`"")
Write-Output '[OK] 已请求 Visual Studio 2026 打开目标'
