#Requires -Version 7.0
# 07 列表分页基线：10 万仓库、50 并发、200 请求
# 用法：pwsh -File tools/perf/ListPaging.ps1
# 说明：压测数据使用 11 位固定 ID 区间，清理上界严格小于真实雪花 ID，避免误删主数据。

param(
    [string]$BaseUrl = "http://127.0.0.1:8773",
    [string]$TenantCode = "default",
    [string]$User = "admin",
    [string]$Pwd = "123456",
    [int]$Rows = 100000,
    [int]$Requests = 200,
    [int]$Concurrency = 50,
    [string]$MysqlHost = "192.168.20.88",
    [string]$MysqlUser = "xf",
    [string]$MysqlPassword = "123456",
    [string]$MysqlDb = "itxinfei_wms",
    [switch]$KeepData
)

$ErrorActionPreference = "Stop"
$BaseId = 990000000000L
$UpperId = $BaseId + $Rows + 1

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

$token = Login
$headers = @{ Authorization = "Bearer $token" }
$tenantId = (Invoke-RestMethod -Method Post -Uri "$BaseUrl/users/info" -Headers $headers).data.user.tenantId

Write-Host "清理上次残留（安全 ID 区间 $BaseId ~ $UpperId）"
mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e "DELETE FROM wms_warehouse WHERE id >= $BaseId AND id < $UpperId;" 2>$null

Write-Host "写入 $Rows 条仓库压测数据"
$seedSql = @"
SET SESSION cte_max_recursion_depth=$($Rows + 1);
INSERT INTO wms_warehouse (id,tenant_id,code,name,type,province,city,area,person_name,status,logic_del,version,create_time,create_name)
WITH RECURSIVE seq AS (SELECT 1 n UNION ALL SELECT n+1 FROM seq WHERE n < $Rows)
SELECT $BaseId + n, $tenantId, CONCAT('PERF',LPAD(n,6,'0')), CONCAT('压测仓',n), 'ZZ','湖北','武汉','洪山','压测',1,1,0,DATE_ADD('2026-01-01', INTERVAL n SECOND),'admin' FROM seq;
"@
$seedFile = Join-Path $env:TEMP "itxinfei-wms_perf_seed.sql"
[IO.File]::WriteAllText($seedFile, $seedSql, [Text.UTF8Encoding]::new($false))
cmd /c "mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb < `"$seedFile`""
Remove-Item $seedFile -Force

$url = "$BaseUrl/warehouse/page?current=1&size=10&descs=createTime"
Write-Host "预热 50 次查询"
1..50 | ForEach-Object { $null = Invoke-RestMethod -Uri $url -Headers $headers -TimeoutSec 20 }
Start-Sleep -Seconds 10
$jobs = 1..$Requests | ForEach-Object { $url }
$results = $jobs | ForEach-Object -Parallel {
    $null = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $null = Invoke-RestMethod -Uri $_ -Headers @{ Authorization = "Bearer $using:token" } -TimeoutSec 20
        $sw.Stop()
        [pscustomobject]@{ ms = $sw.Elapsed.TotalMilliseconds; ok = 1 }
    } catch {
        $sw.Stop()
        [pscustomobject]@{ ms = $sw.Elapsed.TotalMilliseconds; ok = 0 }
    }
} -ThrottleLimit $Concurrency

$ok = @($results | Where-Object ok -eq 1)
$times = @($ok.ms)
$summary = [ordered]@{
    scenario        = "warehouse-page"
    rows            = $Rows
    requests        = $Requests
    concurrency     = $Concurrency
    success         = $ok.Count
    errorRate       = [Math]::Round((1 - $ok.Count / $Requests) * 100, 2)
    p50Ms           = Percentile $times 0.50
    p95Ms           = Percentile $times 0.95
    p99Ms           = Percentile $times 0.99
    maxMs           = if ($times.Count) { [Math]::Round(($times | Measure-Object -Maximum).Maximum, 0) } else { 0 }
    indexHint       = "wms_warehouse(tenant_id, logic_del, create_time)"
    measuredAt      = (Get-Date).ToString("s")
}
$summary | ConvertTo-Json | Tee-Object -FilePath "docs/perf-list-paging.json"
$summary | Format-List

if (-not $KeepData) {
    Write-Host "清理压测数据"
    mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e "DELETE FROM wms_warehouse WHERE id >= $BaseId AND id < $UpperId;" 2>$null
}

if ($summary.success -lt $Requests -or $summary.p95Ms -gt 200 -or $summary.p99Ms -gt 400) {
    throw "列表分页未达标：success=$($summary.success)/$Requests p95=$($summary.p95Ms)ms p99=$($summary.p99Ms)ms"
}
