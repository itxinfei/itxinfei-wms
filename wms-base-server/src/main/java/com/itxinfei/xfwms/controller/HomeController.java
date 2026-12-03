package com.itxinfei.xfwms.controller;

import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 首页看板
 */
@RestController
@RequestMapping("/home")
@Tag(name = "首页看板")
public class HomeController extends BaseController {

    private final ReceivingService receivingService;
    private final GroundingService groundingService;
    private final PickingService pickingService;
    private final HandoverService handoverService;
    private final StockService stockService;
    private final LocationService locationService;
    private final AreaService areaService;
    private final OutboundService outboundService;
    private final ReceiptService receiptService;
    private final IncreaseDecreaseService increaseDecreaseService;
    private final DashboardSnapshotService dashboardSnapshotService;
    private final DeviceService deviceService;

    public HomeController(ReceivingService receivingService, GroundingService groundingService,
                          PickingService pickingService, HandoverService handoverService,
                          StockService stockService, LocationService locationService,
                          AreaService areaService, OutboundService outboundService,
                          ReceiptService receiptService, IncreaseDecreaseService increaseDecreaseService,
                          DashboardSnapshotService dashboardSnapshotService, DeviceService deviceService) {
        this.receivingService = receivingService;
        this.groundingService = groundingService;
        this.pickingService = pickingService;
        this.handoverService = handoverService;
        this.stockService = stockService;
        this.locationService = locationService;
        this.areaService = areaService;
        this.outboundService = outboundService;
        this.receiptService = receiptService;
        this.increaseDecreaseService = increaseDecreaseService;
        this.dashboardSnapshotService = dashboardSnapshotService;
        this.deviceService = deviceService;
    }

    @Operation(summary = "待办统计")
    @GetMapping("/todo")
    public R<Map<String, Object>> todo() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("receiving", countReceiving());
        result.put("grounding", countGrounding());
        result.put("picking", countPicking());
        result.put("handover", countHandover());
        result.put("increaseDecrease", increaseDecreaseService.lambdaQuery()
                .eq(IncreaseDecreaseEntity::getStatus, 1).count());
        result.put("offlineDevice", deviceService.lambdaQuery()
                .eq(DeviceEntity::getStatus, 0)
                .isNotNull(DeviceEntity::getLastHeartbeat)
                .count());
        return success(result);
    }

    @Operation(summary = "库区库位占用")
    @GetMapping("/areaUseStatus")
    public R<List<Map<String, Object>>> areaUseStatus() {
        List<AreaEntity> areas = areaService.list();
        List<Map<String, Object>> result = new ArrayList<>();
        for (AreaEntity area : areas) {
            long total = locationService.lambdaQuery().eq(LocationEntity::getAreaId, area.getId()).count();
            long used = locationService.lambdaQuery()
                    .eq(LocationEntity::getAreaId, area.getId())
                    .eq(LocationEntity::getStatus, 2).count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("areaId", area.getId());
            item.put("areaName", area.getName());
            item.put("total", total);
            item.put("used", used);
            item.put("rate", total == 0 ? 0 : Math.round(used * 100.0 / total));
            result.add(item);
        }
        return success(result);
    }

    @Operation(summary = "库存占用 Top10")
    @GetMapping("/stockUseStatus")
    public R<Map<String, Object>> stockUseStatus() {
        List<StockEntity> stocks = stockService.lambdaQuery()
                .select(StockEntity::getOwnerName, StockEntity::getGoodsName,
                        StockEntity::getTotal, StockEntity::getLocationId)
                .eq(StockEntity::getStatus, 1)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .list();
        Map<String, BigDecimal> byOwner = new HashMap<>();
        Map<String, BigDecimal> byGoods = new HashMap<>();
        Map<String, Set<Long>> ownerLocations = new HashMap<>();
        Map<String, Set<Long>> goodsLocations = new HashMap<>();
        Set<Long> allLocations = new HashSet<>();
        for (StockEntity stock : stocks) {
            BigDecimal qty = stock.getTotal() == null ? BigDecimal.ZERO : stock.getTotal();
            String owner = empty(stock.getOwnerName());
            String goods = empty(stock.getGoodsName());
            byOwner.merge(owner, qty, BigDecimal::add);
            byGoods.merge(goods, qty, BigDecimal::add);
            if (stock.getLocationId() != null) {
                allLocations.add(stock.getLocationId());
                ownerLocations.computeIfAbsent(owner, k -> new HashSet<>()).add(stock.getLocationId());
                goodsLocations.computeIfAbsent(goods, k -> new HashSet<>()).add(stock.getLocationId());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("owner", top(byOwner, ownerLocations, allLocations.size()));
        result.put("goods", top(byGoods, goodsLocations, allLocations.size()));
        result.put("totalLocations", allLocations.size());
        return success(result);
    }

    @Operation(summary = "今日出入库汇总")
    @GetMapping("/sumList")
    public R<Map<String, Object>> sumList(@RequestParam(required = false) Map<String, Object> params) {
        LocalDate today = LocalDate.now();
        long inboundTasks = receivingService.lambdaQuery()
                .ge(ReceivingEntity::getCreateTime, today.atStartOfDay())
                .count();
        long outboundTasks = outboundService.lambdaQuery()
                .ge(OutboundEntity::getCreateTime, today.atStartOfDay())
                .count();
        long received = 0;
        for (ReceivingEntity task : receivingService.lambdaQuery()
                .ge(ReceivingEntity::getCreateTime, today.atStartOfDay()).list()) {
            received += task.getReceivedNum() == null ? 0 : task.getReceivedNum();
        }
        BigDecimal shipped = BigDecimal.ZERO;
        for (OutboundEntity outbound : outboundService.lambdaQuery()
                .eq(OutboundEntity::getStatus, 6)
                .ge(OutboundEntity::getCreateTime, today.atStartOfDay()).list()) {
            shipped = shipped.add(outbound.getGoodsNum() == null ? BigDecimal.ZERO : outbound.getGoodsNum());
        }
        BigDecimal checkDiff = BigDecimal.ZERO;
        for (IncreaseDecreaseEntity item : increaseDecreaseService.lambdaQuery()
                .eq(IncreaseDecreaseEntity::getStatus, 2)
                .ge(IncreaseDecreaseEntity::getCreateTime, today.atStartOfDay()).list()) {
            checkDiff = checkDiff.add(item.getIdNum() == null ? BigDecimal.ZERO : item.getIdNum());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("inbound", inboundTasks);
        result.put("outbound", outboundTasks);
        result.put("receivedNum", received);
        result.put("shippedNum", shipped);
        result.put("checkDiff", checkDiff);
        return success(result);
    }

    @Operation(summary = "看板快照（按日期，默认今天）")
    @GetMapping("/snapshot")
    public R<List<DashboardSnapshotEntity>> snapshot(@RequestParam(required = false) String date) {
        LocalDate day = LocalDate.now();
        if (date != null && !date.isBlank()) {
            try {
                day = LocalDate.parse(date);
            } catch (Exception e) {
                throw new com.itxinfei.xfwms.common.base.BizException("日期格式应为 yyyy-MM-dd");
            }
        }
        return success(dashboardSnapshotService.lambdaQuery()
                .eq(DashboardSnapshotEntity::getSnapshotDate, day)
                .orderByAsc(DashboardSnapshotEntity::getMetric)
                .list());
    }

    private long countReceiving() {
        return receivingService.lambdaQuery().in(ReceivingEntity::getStatus, 0, 1).count();
    }

    private long countGrounding() {
        return groundingService.lambdaQuery().in(GroundingEntity::getStatus, 0, 1).count();
    }

    private long countPicking() {
        return pickingService.lambdaQuery().in(PickingEntity::getStatus, 0, 1).count();
    }

    private long countHandover() {
        return handoverService.lambdaQuery().in(HandoverEntity::getStatus, 0, 1).count();
    }

    private String empty(String value) {
        return value == null ? "" : value;
    }

    private List<Map<String, Object>> top(Map<String, BigDecimal> data,
                                          Map<String, Set<Long>> locations,
                                          int totalLocations) {
        return data.entrySet().stream()
                .filter(e -> !e.getKey().isBlank() && e.getValue().signum() > 0)
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(10)
                .map(e -> {
                    int locationCount = locations.getOrDefault(e.getKey(), Set.of()).size();
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("qty", e.getValue());
                    item.put("locations", locationCount);
                    item.put("locationRate", totalLocations == 0 ? 0
                            : Math.round(locationCount * 100.0 / totalLocations));
                    return item;
                })
                .toList();
    }
}
