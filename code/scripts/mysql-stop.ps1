# 递点 · 本机 MySQL 8.4 停止脚本（I-00）
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/mysql-stop.ps1
$mysqladmin = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqladmin.exe'
$ErrorActionPreference = 'Continue'

& $mysqladmin -h 127.0.0.1 -P 3306 -u root -proot shutdown 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) { Write-Output '[OK] 已通过 mysqladmin shutdown 停止 MySQL'; exit 0 }

$p = Get-Process mysqld -ErrorAction SilentlyContinue
if ($p) {
  $p | Stop-Process -Force -ErrorAction SilentlyContinue
  Write-Output '[OK] 已强制结束 mysqld 进程'
  exit 0
}
Write-Output '[OK] MySQL 未在运行'
exit 0
