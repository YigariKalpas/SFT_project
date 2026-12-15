# 递点 · 本机 MySQL 8.4 启动脚本（I-00）
# 说明： 本机 MySQL 以 winget 安装（Oracle.MySQL 8.4.9），未注册 Windows 服务；
#        本脚本以隐藏窗口方式启动 mysqld（配置文件 C:\ProgramData\MySQL\MySQL Server 8.4\my.ini），等待 3306 就绪。
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/mysql-start.ps1
param([int]$Port = 3306)

$mysqld = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe'
$ini = 'C:\ProgramData\MySQL\MySQL Server 8.4\my.ini'
$ErrorActionPreference = 'Continue'

function Test-Port([int]$p) {
  try {
    $t = New-Object System.Net.Sockets.TcpClient
    $ok = $t.ConnectAsync('127.0.0.1', $p).Wait(300)
    $t.Close()
    return $ok
  } catch { return $false }
}

if (Test-Port $Port) {
  Write-Output ("[OK] MySQL 已在运行（127.0.0.1:{0}）" -f $Port)
  exit 0
}
if (-not (Test-Path -LiteralPath $mysqld)) {
  Write-Output ("[FAIL] 未找到 {0}；请先安装 MySQL 8（winget install --id Oracle.MySQL -e）" -f $mysqld)
  exit 1
}
if (-not (Test-Path -LiteralPath $ini)) {
  Write-Output ("[FAIL] 未找到配置文件 {0}" -f $ini)
  exit 1
}

Start-Process -FilePath $mysqld -ArgumentList @("--defaults-file=`"$ini`"") -WindowStyle Hidden
$up = $false
for ($i = 0; $i -lt 30; $i++) {
  Start-Sleep -Milliseconds 1000
  if (Test-Port $Port) { $up = $true; break }
}
if ($up) {
  Write-Output ("[OK] MySQL 已启动（127.0.0.1:{0}，数据目录 C:\ProgramData\MySQL\MySQL Server 8.4\Data）" -f $Port)
  exit 0
} else {
  Write-Output '[FAIL] MySQL 启动超时，请查看 C:\ProgramData\MySQL\MySQL Server 8.4\mysqld.err'
  exit 1
}
