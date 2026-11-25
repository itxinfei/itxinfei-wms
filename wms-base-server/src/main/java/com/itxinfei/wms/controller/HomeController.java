package com.itxinfei.wms.controller;

import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.*;
import com.itxinfei.wms.service.*;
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

    public HomeController(ReceivingService receivingService, GroundingService groundingService,
                          PickingService pickingService, HandoverService handoverService,
                          StockService stockService, LocationService locationService,
                          AreaService areaService, OutboundService outboundService,
                          ReceiptService receiptService, IncreaseDecreaseService increaseDecreaseService) {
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
                .select(StockEntity::getOwnerName, StockEntity::getGoodsName, StockEntity::getTotal)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .list();
        Map<String, BigDecimal> byOwner = new HashMap<>();
        Map<String, BigDecimal> byGoods = new HashMap<>();
        for (StockEntity stock : stocks) {
            BigDecimal qty = stock.getTotal() == null ? BigDecimal.ZERO : stock.getTotal();
            byOwner.merge(empty(stock.getOwnerName()), qty, BigDecimal::add);
            byGoods.merge(empty(stock.getGoodsName()), qty, BigDecimal::add);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("owner", top(byOwner));
        result.put("goods", top(byGoods));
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
        long shipped = 0;
        for (OutboundEntity outbound : outboundService.lambdaQuery()
                .eq(OutboundEntity::getStatus, 6)
                .ge(OutboundEntity::getCreateTime, today.atStartOfDay()).list()) {
            shipped += outbound.getGoodsNum() == null ? 0 : outbound.getGoodsNum();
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

    private List<Map<String, Object>> top(Map<String, BigDecimal> data) {
        return data.entrySet().stream()
                .filter(e -> !e.getKey().isBlank() && e.getValue().signum() > 0)
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(10)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("qty", e.getValue());
                    return item;
                })
                .toList();
    }
}
