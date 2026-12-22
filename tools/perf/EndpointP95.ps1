#Requires -Version 7.0
# 07 非功能验收：单据详情 200 行、首页看板四接口并发
# 用法：pwsh -File tools/perf/EndpointP95.ps1
# 说明：单据使用固定 11 位 ID 造数，明细 200 行，结束后按固定 ID 精确清理。

param(
    [string]$BaseUrl = "http://127.0.0.1:8773",
    [string]$TenantCode = "default",
    [string]$User = "admin",
    [string]$Pwd = "123456",
    [int]$DetailRequests = 100,
    [int]$HomeRequests = 200,
    [int]$DetailConcurrency = 1,
    [int]$HomeConcurrency = 20,
    [string]$MysqlHost = "192.168.20.88",
    [string]$MysqlUser = "xf",
    [string]$MysqlPassword = "123456",
    [string]$MysqlDb = "itxinfei_wms"
)

$ErrorActionPreference = "Continue"
$OutboundId = "993000000000001"
$ListBaseId = "993000000000101"
$Rows = 200

function Login {
    $r = Invoke-RestMethod -Method Post -Uri "$BaseUrl/users/login" -ContentType "application/json" `
        -Body (@{ user = $User; pwd = $Pwd; tenantCode = $TenantCode } | ConvertTo-Json)
    if ($r.code -ne 200) { throw "登录失败：$($r.message)" }
    return $r.data.token
}

function Percentile($values, [double]$p) {
    $sorted = @($values | Sort-Object)
    if ($sorted.Count -eq 0) { return 0 }
    $index = [Math]::Min($sorted.Count - 1, [Math]::Ceiling($sorted.Count * $p) - 1)
    return [Math]::Round($sorted[$index], 0)
}

function Stats($items) {
    $ok = @($items | Where-Object ok -eq 1)
    $times = @($ok.ms)
    return [ordered]@{
        success = $ok.Count
        total   = $items.Count
        p50Ms   = Percentile $times 0.50
        p95Ms   = Percentile $times 0.95
        p99Ms   = Percentile $times 0.99
        maxMs   = if ($times.Count) { [Math]::Round(($times | Measure-Object -Maximum).Maximum, 0) } else { 0 }
    }
}

$token = Login
$headers = @{ Authorization = "Bearer $token" }
$tenantId = (Invoke-RestMethod -Method Post -Uri "$BaseUrl/users/info" -Headers $headers).data.user.tenantId

Write-Host "清理上次残留并造 200 行单据明细"
mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e @"
DELETE FROM wms_outbound_list WHERE master_id = $OutboundId;
DELETE FROM wms_outbound WHERE id = $OutboundId;
INSERT INTO wms_outbound (id,tenant_id,code,warehouse_id,warehouse_name,owner_id,owner_name,type,status,goods_num,goods_total,volume_total,wave_status,logic_del,version,create_time,create_name)
VALUES ($OutboundId,$tenantId,'PERF-DETAIL-200',2125496398366420993,'PDA验证仓92804',2125496403789656065,'PDA验证货主92804','SALE',1,200,0,0,0,1,0,NOW(),'admin');
INSERT INTO wms_outbound_list (id,tenant_id,master_id,goods_id,goods_code,goods_name,outbound_num,picking_num,difference_num,status,logic_del,version,create_time,create_name)
WITH RECURSIVE seq AS (SELECT 1 n UNION ALL SELECT n+1 FROM seq WHERE n < $Rows)
SELECT $ListBaseId + n,$tenantId,$OutboundId,2125496404427190274,'PDAGOOD92804','PDA验证货品',1,0,0,1,1,0,NOW(),'admin' FROM seq;
"@ 2>$null

$detailUrl = "$BaseUrl/outbound/detail/$OutboundId"
$detailProbe = Invoke-RestMethod -Uri $detailUrl -Headers $headers -TimeoutSec 20
if ([int]$detailProbe.data.idList.Count -ne $Rows) { throw "详情明细造数失败：$($detailProbe.data.idList.Count)/$Rows" }

Write-Host "测单据详情 200 行，$DetailRequests 请求并发 $DetailConcurrency"
$detailJobs = 1..$DetailRequests | ForEach-Object { $detailUrl }
$details = $detailJobs | ForEach-Object -Parallel {
    $null = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $r = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
        $sw.Stop()
        [pscustomobject]@{ ok = if ($r.code -eq 200) { 1 } else { 0 }; ms = $sw.Elapsed.TotalMilliseconds }
    } catch {
        $sw.Stop()
        [pscustomobject]@{ ok = 0; ms = $sw.Elapsed.TotalMilliseconds }
    }
} -ThrottleLimit $DetailConcurrency
$detailStats = Stats $details

Write-Host "测首页看板四接口并发，$HomeRequests 请求并发 $HomeConcurrency"
$homeUrls = @(
    "$BaseUrl/home/todo",
    "$BaseUrl/home/areaUseStatus",
    "$BaseUrl/home/stockUseStatus",
    "$BaseUrl/home/sumList"
)
$homeJobs = 1..$HomeRequests | ForEach-Object { $homeUrls[$_ % $homeUrls.Count] }
$homes = $homeJobs | ForEach-Object -Parallel {
    $null = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $r = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
        $sw.Stop()
        [pscustomobject]@{ ok = if ($r.code -eq 200) { 1 } else { 0 }; ms = $sw.Elapsed.TotalMilliseconds }
    } catch {
        $sw.Stop()
        [pscustomobject]@{ ok = 0; ms = $sw.Elapsed.TotalMilliseconds }
    }
} -ThrottleLimit $HomeConcurrency
$homeStats = Stats $homes

$summary = [ordered]@{
    scenario        = "detail-200-lines-and-home-dashboard"
    detail          = $detailStats
    home            = $homeStats
    measuredAt      = (Get-Date).ToString("s")
}
$summary | ConvertTo-Json -Depth 4 | Tee-Object -FilePath "docs/perf-endpoints.json"
$summary | ConvertTo-Json -Depth 4

Write-Host "清理 200 行单据"
mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e @"
DELETE FROM wms_outbound_list WHERE master_id = $OutboundId;
DELETE FROM wms_outbound WHERE id = $OutboundId;
"@ 2>$null

if ($detailStats.total -eq 0 -or $detailStats.success / $detailStats.total -lt 0.995) { throw "详情请求错误率超过 0.5%" }
if ($detailStats.p95Ms -gt 300) { throw "单据详情 P95 未达标：$($detailStats.p95Ms)ms > 300ms" }
if ($homeStats.total -eq 0 -or $homeStats.success / $homeStats.total -lt 0.995) { throw "首页看板请求错误率超过 0.5%" }
if ($homeStats.p95Ms -gt 800) { throw "首页看板 P95 未达标：$($homeStats.p95Ms)ms > 800ms" }
