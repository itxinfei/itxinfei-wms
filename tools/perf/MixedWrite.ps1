#Requires -Version 7.0
# 07 200 并发混合读写 + 50 并发同批次库存扣减
# 用法：pwsh -File tools/perf/MixedWrite.ps1
# 说明：
#   1) 用独立货品和固定 11 位库存 ID 造 50 件同批次库存，避免占用真实测试主数据；
#   2) 50 个出库建单（写）+ 150 个分页查询（读）同时发起；
#   3) 50 个出库单并发拣货、并发交接，验证同一库存行不超卖且扣减准确；
#   4) 无论成功失败，按本次返回的出库单 ID 精确清理，不按宽区间删除。

param(
    [string]$BaseUrl = "http://127.0.0.1:8773",
    [string]$TenantCode = "default",
    [string]$User = "admin",
    [string]$Pwd = "123456",
    [int]$Writes = 50,
    [int]$Reads = 150,
    [int]$Concurrency = 50,
    [string]$MysqlHost = "192.168.20.88",
    [string]$MysqlUser = "xf",
    [string]$MysqlPassword = "123456",
    [string]$MysqlDb = "itxinfei_wms",
    [switch]$KeepData
)

$ErrorActionPreference = "Continue"
$WarehouseId = "2125496398366420993"
$OwnerId = "2125496403789656065"
$GoodsId = "992000000000001"
$GoodsCode = "PERFGOOD50K"
$GoodsName = "并发压测货品"
$StockId = "991000000000001"
$BatchNo = "PERF50K"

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

Write-Host "清理上次残留"
mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e "DELETE FROM wms_stock WHERE id = $StockId; DELETE FROM wms_goods WHERE id = $GoodsId;" 2>$null

Write-Host "造独立压测货品与 $Writes 件同批次库存 stockId=$StockId batch=$BatchNo"
mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e @"
INSERT INTO wms_goods (id,tenant_id,code,name,unit,status,remark,logic_del,version,create_time)
VALUES ($GoodsId,$tenantId,'$GoodsCode','$GoodsName','件',1,'并发压测专用',1,0,NOW());
INSERT INTO wms_stock (id,tenant_id,warehouse_id,warehouse_name,location_id,location_code,location_name,owner_id,owner_code,owner_name,goods_id,goods_code,goods_name,batch_no,total,frozen,free,status,logic_del,version,create_time)
VALUES ($StockId,$tenantId,$WarehouseId,'PDA验证仓92804',2125496402065797122,'PDA-LOC-92804','PDA-LOC-92804',$OwnerId,'PDAOW92804','PDA验证货主92804',$GoodsId,'$GoodsCode','$GoodsName','$BatchNo',$Writes,0,$Writes,1,1,0,NOW());
"@ 2>$null

$createJobs = 1..$Writes | ForEach-Object {
    $n = $_
    [pscustomobject]@{
        kind   = "create"
        method = "POST"
        url    = "$BaseUrl/outbound"
        body   = (@{
                warehouseId = $WarehouseId
                ownerId     = $OwnerId
                type        = "SALE"
                goodsNum    = 1
                remark      = "并发压测单 $n"
                lists       = @(@{
                        goodsId     = $GoodsId
                        goodsCode   = $GoodsCode
                        goodsName   = $GoodsName
                        outboundNum = 1
                    })
            } | ConvertTo-Json -Depth 5)
    }
}
$readUrls = @(
    "$BaseUrl/warehouse/page?current=1&size=10&descs=createTime",
    "$BaseUrl/stock/page?current=1&size=10&descs=createTime",
    "$BaseUrl/outbound/page?current=1&size=10&descs=createTime"
)
$readJobs = 1..$Reads | ForEach-Object {
    [pscustomobject]@{
        kind   = "read"
        method = "GET"
        url    = $readUrls[$_ % $readUrls.Count]
        body   = $null
    }
}
$jobs = @($createJobs + $readJobs)

Write-Host "发起 $($jobs.Count) 个请求，并发 $Concurrency"
$mixed = $jobs | ForEach-Object -Parallel {
    $job = $_
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $params = @{
            Uri        = $job.url
            Headers    = @{ Authorization = "Bearer $using:token" }
            TimeoutSec = 20
        }
        if ($job.method -eq "POST") {
            $params.Method = "Post"
            $params.ContentType = "application/json"
            $params.Body = $job.body
        }
        $r = Invoke-RestMethod @params
        $sw.Stop()
        [pscustomobject]@{
            kind = $job.kind
            ok   = if ($r.code -eq 200) { 1 } else { 0 }
            ms   = $sw.Elapsed.TotalMilliseconds
            id   = if ($job.kind -eq "create" -and $r.data.id) { [string]$r.data.id } else { $null }
            code = $r.code
            msg  = $r.message
        }
    } catch {
        $sw.Stop()
        [pscustomobject]@{
            kind = $job.kind; ok = 0; ms = $sw.Elapsed.TotalMilliseconds; id = $null;
            code = 0; msg = $_.Exception.Message
        }
    }
} -ThrottleLimit $Concurrency

$mixedStats = Stats $mixed
$writeIds = @($mixed | Where-Object { $_.kind -eq "create" -and $_.ok -eq 1 } | Select-Object -ExpandProperty id -Unique)
$writeIds = @($writeIds | Where-Object { $_ -match '^\d+$' })
Write-Host "建单成功 $($writeIds.Count)/$Writes"

Write-Host "对 $($writeIds.Count) 张单并发转拣货"
$pickJobs = $writeIds | ForEach-Object {
    [pscustomobject]@{ id = $_; body = (@{ ids = @($_) } | ConvertTo-Json) }
}
$picks = $pickJobs | ForEach-Object -Parallel {
    $job = $_
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $r = Invoke-RestMethod -Method Post -Uri "$($using:BaseUrl)/outbound/picking" `
            -Headers @{ Authorization = "Bearer $using:token" } -ContentType "application/json" `
            -Body $job.body -TimeoutSec 20
        $sw.Stop()
        [pscustomobject]@{ ok = if ($r.code -eq 200) { 1 } else { 0 }; ms = $sw.Elapsed.TotalMilliseconds; code = $r.code; msg = $r.message }
    } catch {
        $sw.Stop()
        [pscustomobject]@{ ok = 0; ms = $sw.Elapsed.TotalMilliseconds; code = 0; msg = $_.Exception.Message }
    }
} -ThrottleLimit $Concurrency
$pickStats = Stats $picks

Write-Host "为 $($writeIds.Count) 张单建交接任务"
$handoverIds = @()
foreach ($oid in $writeIds) {
    try {
        $r = Invoke-RestMethod -Method Post -Uri "$BaseUrl/handover" -Headers $headers -ContentType "application/json" `
            -Body (@{ masterId = $oid; actualNum = 1 } | ConvertTo-Json) -TimeoutSec 20
        if ($r.code -eq 200 -and $r.data.id) { $handoverIds += [string]$r.data.id }
    } catch { }
}
Write-Host "交接任务 $($handoverIds.Count)/$($writeIds.Count)，并发完成交接"
$handovers = $handoverIds | ForEach-Object -Parallel {
    $sw = [Diagnostics.Stopwatch]::StartNew()
    try {
        $r = Invoke-RestMethod -Method Put -Uri "$($using:BaseUrl)/handover/complete" `
            -Headers @{ Authorization = "Bearer $using:token" } -ContentType "application/json" `
            -Body (@{ id = $_; actualNum = 1 } | ConvertTo-Json) -TimeoutSec 20
        $sw.Stop()
        [pscustomobject]@{ ok = if ($r.code -eq 200) { 1 } else { 0 }; ms = $sw.Elapsed.TotalMilliseconds; code = $r.code; msg = $r.message }
    } catch {
        $sw.Stop()
        [pscustomobject]@{ ok = 0; ms = $sw.Elapsed.TotalMilliseconds; code = 0; msg = $_.Exception.Message }
    }
} -ThrottleLimit $Concurrency
$handoverStats = Stats $handovers

$stock = mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -N `
    -e "SELECT total,frozen,free FROM wms_stock WHERE id = $StockId;" 2>$null
$stockParts = ($stock -split "`t")
$total = [decimal]$stockParts[0]
$frozen = [decimal]$stockParts[1]
$free = [decimal]$stockParts[2]
$oversold = ($total -lt $frozen) -or ($total -lt ($total - $free))

$summary = [ordered]@{
    scenario          = "mixed-200-read-write-and-50-stock-deduction"
    writes            = $Writes
    reads             = $Reads
    concurrency       = $Concurrency
    mixedSuccess      = $mixedStats.success
    mixedTotal        = $mixedStats.total
    mixedErrorRate    = if ($mixedStats.total -gt 0) { [Math]::Round((1 - $mixedStats.success / $mixedStats.total) * 100, 2) } else { 100 }
    mixedP50Ms        = $mixedStats.p50Ms
    mixedP95Ms        = $mixedStats.p95Ms
    mixedP99Ms        = $mixedStats.p99Ms
    mixedMaxMs        = $mixedStats.maxMs
    createdOrders     = $writeIds.Count
    pickedSuccess     = $pickStats.success
    pickP95Ms         = $pickStats.p95Ms
    handoverSuccess   = $handoverStats.success
    handoverP95Ms     = $handoverStats.p95Ms
    stockTotal        = $total
    stockFrozen       = $frozen
    stockFree         = $free
    oversold          = $oversold
    measuredAt        = (Get-Date).ToString("s")
}
$summary | ConvertTo-Json | Tee-Object -FilePath "docs/perf-mixed-write.json"
$summary | Format-List

if (-not $KeepData) {
    Write-Host "按出库单 ID 清理压测单据与库存"
    $idList = if ($writeIds.Count -gt 0) { $writeIds -join "," } else { "NULL" }
    mysql -h $MysqlHost -u $MysqlUser --password=$MysqlPassword -D $MysqlDb -e @"
DELETE FROM wms_handover_list WHERE outbound_id IN ($idList);
DELETE FROM wms_picking_list WHERE outbound_id IN ($idList);
DELETE FROM wms_stock_record WHERE source_id IN ($idList);
DELETE FROM wms_shortage WHERE master_id IN ($idList);
DELETE FROM wms_handover WHERE master_id IN ($idList);
DELETE FROM wms_picking WHERE master_id IN ($idList);
DELETE FROM wms_outbound_list WHERE master_id IN ($idList);
DELETE FROM wms_outbound WHERE id IN ($idList);
DELETE FROM wms_stock WHERE id = $StockId;
DELETE FROM wms_goods WHERE id = $GoodsId;
"@ 2>$null
}

if ($mixedStats.total -eq 0 -or $mixedStats.success / $mixedStats.total -lt 0.995) { throw "混合读写错误率超过 0.5%" }
if ($oversold -or $frozen -gt $Writes -or $free -lt 0) { throw "库存发生超卖：total=$total frozen=$frozen free=$free" }
if ($pickStats.success -lt $writeIds.Count) { throw "存在拣货失败：$($pickStats.success)/$($writeIds.Count)" }
if ($handoverStats.success -lt $writeIds.Count) { throw "存在交接失败：$($handoverStats.success)/$($writeIds.Count)" }
if ($total -ne 0 -or $frozen -ne 0 -or $free -ne 0) { throw "交接后库存未扣减到 0：total=$total frozen=$frozen free=$free" }
