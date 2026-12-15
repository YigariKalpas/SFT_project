# 递点 · MySQL 建库与种子数据脚本（I-00 / 配合 I-01）
# 作用： 在 127.0.0.1:3306 的 MySQL 8 上创建 didian 库，执行 schema.sql 与 data-mysql.sql。
# 说明： 默认账号 root/root（与 application.yml 一致）；-Reset 会先删除并重建 didian 库（清空数据，请确认）。
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/mysql-init.ps1 [-Reset]
param([switch]$Reset)

$mysql = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe'
$res = Join-Path (Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)) 'src\main\resources'
$db = 'didian'
$ErrorActionPreference = 'Continue'

if (-not (Test-Path -LiteralPath $mysql)) { Write-Output ("[FAIL] 未找到 {0}" -f $mysql); exit 1 }

$ddl = if ($Reset) {
  "DROP DATABASE IF EXISTS $db; CREATE DATABASE $db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
} else {
  "CREATE DATABASE IF NOT EXISTS $db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
}
& $mysql -h 127.0.0.1 -P 3306 -u root -proot --default-character-set=utf8mb4 -e $ddl 2>$null
if ($LASTEXITCODE -ne 0) { Write-Output '[FAIL] 无法连接 MySQL 或建库失败（请先运行 scripts/mysql-start.ps1，并确认 root 口令为 root）'; exit 1 }

$schema = Join-Path $res 'schema.sql'
$seed = Join-Path $res 'data-mysql.sql'
cmd /c "`"$mysql`" -h127.0.0.1 -uroot -proot --default-character-set=utf8mb4 $db < `"$schema`"" 2>$null
if ($LASTEXITCODE -ne 0) { Write-Output '[FAIL] schema.sql 执行失败'; exit 1 }
cmd /c "`"$mysql`" -h127.0.0.1 -uroot -proot --default-character-set=utf8mb4 $db < `"$seed`"" 2>$null
if ($LASTEXITCODE -ne 0) { Write-Output '[FAIL] data-mysql.sql 执行失败'; exit 1 }

$q = "select count(*) as tables_cnt from information_schema.tables where table_schema='$db'; select count(*) as users from user; select count(*) as stations from station; select count(*) as parcels from parcel; select count(*) as rules from pricing_rule;"
& $mysql -h 127.0.0.1 -P 3306 -u root -proot --default-character-set=utf8mb4 $db -e $q 2>$null
Write-Output ("[OK] didian 建库与种子完成（14 张表；数量见上表；MySQL 8.4）")
exit 0
