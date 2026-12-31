# 递点 · 启动冒烟自查脚本（I-00）
# 作用： 以指定 profile 启动打包后的应用，验证端口、批次派发与任务确认接口后自动退出。
# 用法： powershell -NoProfile -ExecutionPolicy Bypass -File scripts/smoke.ps1                  # 默认 h2（内存库，可重复运行）
#        powershell -NoProfile -ExecutionPolicy Bypass -File scripts/smoke.ps1 -Profile mysql   # MySQL 模式（先 scripts/mysql-init.ps1 -Reset 重置数据）
# 前置： 先执行 package（未生成 jar 时本脚本会自动调用 scripts/mvn.ps1 package）
param([int]$Port = 8080, [switch]$NoBuild, [string]$Profile = 'h2')
$ErrorActionPreference = 'Continue'

$codeDir = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$jar = Join-Path $codeDir 'target\didian-0.1.0.jar'
$script:failed = 0
function Report([string]$name, [bool]$ok, [string]$detail) {
  $tag = if ($ok) { 'PASS' } else { 'FAIL' }
  Write-Output ("[{0}] {1} :: {2}" -f $tag, $name, $detail)
  if (-not $ok) { $script:failed++ }
}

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
  foreach ($exe in $cands) {
    if (Test-Path -LiteralPath $exe) { return $exe }
  }
  return $null
}

if (-not (Test-Path -LiteralPath $jar)) {
  if ($NoBuild) { Write-Output 'SELF-CHECK: FAIL（未找到 jar 且指定了 -NoBuild）'; exit 1 }
  Write-Output '[info] 未找到 jar，先执行 package ...'
  & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $codeDir 'scripts\mvn.ps1') package | Out-Null
}
$jarOk = Test-Path -LiteralPath $jar
Report '可执行 jar' $jarOk $jar
if (-not $jarOk) { Write-Output 'SELF-CHECK: FAIL'; exit 1 }

$java = Find-JavaExe
Report 'JDK 可执行文件' ([bool]$java) ("{0}" -f $java)
if (-not $java) { Write-Output 'SELF-CHECK: FAIL'; exit 1 }

$busy = $false
try { $busy = [bool](New-Object System.Net.Sockets.TcpClient).ConnectAsync('127.0.0.1', $Port).Wait(300) } catch { }
Report ("端口 {0} 空闲" -f $Port) (-not $busy) $(if ($busy) { '被占用，请先停止占用进程' } else { 'free' })
if ($busy) { Write-Output 'SELF-CHECK: FAIL'; exit 1 }

$outLog = Join-Path $codeDir 'target\smoke-run.log'
$errLog = Join-Path $codeDir 'target\smoke-run.err.log'
if ($Profile) { $env:SPRING_PROFILES_ACTIVE = $Profile } else { Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue }
Report '激活 profile' $true $(if ($Profile) { $Profile } else { '(默认 MySQL，application.yml)' })
$proc = Start-Process -FilePath $java -ArgumentList @('-jar', "`"$jar`"", "--server.port=$Port") -PassThru -WindowStyle Hidden `
  -RedirectStandardOutput $outLog -RedirectStandardError $errLog

function Invoke-Api([string]$url, [string]$method, [string]$body = $null, [string]$token = $null) {
  $req = [System.Net.WebRequest]::Create($url)
  $req.Method = $method
  $req.Timeout = 15000
  if (-not [string]::IsNullOrEmpty($token)) {
    $req.Headers.Add('Authorization', 'Bearer ' + $token)
  }
  if (-not [string]::IsNullOrEmpty($body)) {
    $req.ContentType = 'application/json; charset=utf-8'
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($body)
    $req.ContentLength = $bytes.Length
    $st = $req.GetRequestStream()
    $st.Write($bytes, 0, $bytes.Length)
    $st.Close()
  }
  $resp = $req.GetResponse()
  try {
    $sr = New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)
    return @{ status = [int]$resp.StatusCode; body = $sr.ReadToEnd() }
  } finally {
    $resp.Close()
  }
}

function Get-LoginToken([string]$username) {
  $loginBody = '{"username":"' + $username + '","password":"Dd#123456"}'
  $res = Invoke-Api ("http://127.0.0.1:{0}/api/auth/login" -f $Port) 'POST' $loginBody
  $obj = $res.body | ConvertFrom-Json
  if ($res.status -eq 200 -and $obj.code -eq 1) { return $obj.data.token }
  return $null
}

$started = $false
for ($i = 0; $i -lt 60; $i++) {
  Start-Sleep -Milliseconds 1000
  if ($proc.HasExited) { break }
  try {
    $t = New-Object System.Net.Sockets.TcpClient
    $okConn = $t.ConnectAsync('127.0.0.1', $Port).Wait(300)
    $t.Close()
    if ($okConn) { $started = $true; break }
  } catch { }
}
Report ("应用启动（http://127.0.0.1:{0}）" -f $Port) $started $(if ($started) { 'Tomcat 已监听' } else { '超时未监听，见 target/smoke-run.log' })

$runOk = $false; $ackOk = $false
if ($started) {
  $stationToken = Get-LoginToken 'station1'
  $riderToken = Get-LoginToken 'rider1'
  $studentToken = Get-LoginToken 'student1'
  $loginOk = [bool]($stationToken -and $riderToken -and $studentToken)
  Report '登录换取 Token（station1/rider1/student1）' $loginOk $(if ($loginOk) { 'ok' } else { 'login failed' })
  try {
    $r = Invoke-Api ("http://127.0.0.1:{0}/api/task/batch/run?stationId=1" -f $Port) 'POST' $null $stationToken
    $json = $r.body | ConvertFrom-Json
    $runOk = ($r.status -eq 200 -and $json.code -eq 1)
    Report 'POST /api/task/batch/run?stationId=1' $runOk (($r.body -replace '\s+', ' '))
  } catch {
    Report 'POST /api/task/batch/run?stationId=1' $false $_.Exception.Message
  }
  try {
    $r2 = Invoke-Api ("http://127.0.0.1:{0}/api/task/1/ack?riderId=1" -f $Port) 'POST' $null $riderToken
    $json2 = $r2.body | ConvertFrom-Json
    $ackOk = ($r2.status -eq 200 -and $json2.code -eq 1 -and $json2.data -eq $true)
    Report 'POST /api/task/1/ack?riderId=1' $ackOk (($r2.body -replace '\s+', ' '))
  } catch {
    Report 'POST /api/task/1/ack?riderId=1' $false $_.Exception.Message
  }
  try {
    $q = Invoke-Api ("http://127.0.0.1:{0}/api/billing/quote" -f $Port) 'POST' '{"stationId":1,"sizeTier":"M","distanceTier":"CROSS_CAMPUS","fragile":false}'
    $jq = $q.body | ConvertFrom-Json
    $quoteOk = ($q.status -eq 200 -and $jq.code -eq 1 -and $jq.data.price -eq 5)
    Report 'POST /api/billing/quote（匿名，M/跨校区 → 5 元）' $quoteOk (($q.body -replace '\s+', ' '))
  } catch {
    Report 'POST /api/billing/quote' $false $_.Exception.Message
  }
  try {
    $m = Invoke-Api ("http://127.0.0.1:{0}/api/messages?userId=4" -f $Port) 'GET' $null $studentToken
    $jm = $m.body | ConvertFrom-Json
    $msgOk = ($m.status -eq 200 -and $jm.code -eq 1 -and $jm.data.total -ge 1)
    Report 'GET /api/messages?userId=4' $msgOk (($m.body -replace '\s+', ' '))
  } catch {
    Report 'GET /api/messages?userId=4' $false $_.Exception.Message
  }
}

if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue }
Start-Sleep -Milliseconds 500

if ($script:failed -eq 0) { Write-Output 'SELF-CHECK: PASS（启动冒烟通过，已自动停止应用）' }
else { Write-Output ("SELF-CHECK: FAIL（{0} 项未通过）" -f $script:failed) }
exit $(if ($script:failed -eq 0) { 0 } else { 1 })
