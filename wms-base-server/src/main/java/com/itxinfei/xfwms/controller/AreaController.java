package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.LocationService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 库区
 */
@Slf4j
@RestController
@RequestMapping("/area")
@Tag(name = "库区")
public class AreaController extends BaseController {

    private final AreaService areaService;
    private final LocationService locationService;
    private final WarehouseService warehouseService;
    private final StockService stockService;

    public AreaController(AreaService areaService, LocationService locationService,
                          WarehouseService warehouseService, StockService stockService) {
        this.areaService = areaService;
        this.locationService = locationService;
        this.warehouseService = warehouseService;
        this.stockService = stockService;
    }

    @Operation(summary = "分页查询库区")
    @GetMapping("/pageDetail")
    public R<IPage<AreaEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<AreaEntity> page = getPage();
        IPage<AreaEntity> result = areaService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询库区")
    @GetMapping("/list")
    public R<List<AreaEntity>> list(@RequestParam Map<String, Object> data) {
        return success(areaService.list(data));
    }

    @Operation(summary = "库区-库位树（货主授权选择用）")
    @GetMapping("/tree")
    public R<List<Map<String, Object>>> tree(
            @RequestParam(name = "仓库id", required = false) String warehouseIdCn,
            @RequestParam(required = false) Long warehouseId) {
        Long target = warehouseId != null ? warehouseId
                : (warehouseIdCn == null || warehouseIdCn.isBlank() ? null : Long.valueOf(warehouseIdCn));
        List<AreaEntity> areas = areaService.lambdaQuery()
                .eq(target != null, AreaEntity::getWarehouseId, target)
                .orderByAsc(AreaEntity::getCode)
                .list();
        List<Map<String, Object>> result = new ArrayList<>();
        for (AreaEntity area : areas) {
            Map<String, Object> node = new HashMap<>();
            node.put("value", area.getId());
            node.put("label", area.getName());
            node.put("ownerId", null);
            List<Map<String, Object>> children = new ArrayList<>();
            for (LocationEntity location : locationService.lambdaQuery()
                    .eq(LocationEntity::getAreaId, area.getId())
                    .orderByAsc(LocationEntity::getCode).list()) {
                Map<String, Object> child = new HashMap<>();
                child.put("value", location.getId());
                child.put("label", location.getName());
                child.put("ownerId", null);
                children.add(child);
            }
            node.put("children", children);
            result.add(node);
        }
        return success(result);
    }

    @Operation(summary = "库区详情")
    @GetMapping("/{id}")
    public R<AreaEntity> get(@PathVariable Long id) {
        return success(requireFound(areaService.getById(id)));
    }

    @Operation(summary = "库区总览")
    @GetMapping("/overview/{id}")
    public R<Map<String, Object>> overview(@PathVariable Long id) {
        AreaEntity area = areaService.getById(id);
        if (area == null) {
            throw new BizException("库区不存在");
        }
        long total = locationService.lambdaQuery().eq(LocationEntity::getAreaId, id).count();
        long occupied = locationService.lambdaQuery()
                .eq(LocationEntity::getAreaId, id)
                .in(LocationEntity::getStatus, 2, 3)
                .count();
        Map<String, Object> result = new HashMap<>();
        result.put("area", area);
        result.put("locationCount", total);
        result.put("occupiedCount", occupied);
        result.put("occupiedRate", total == 0 ? 0 : Math.round(occupied * 10000.0 / total) / 100.0);
        BigDecimal stockNum = BigDecimal.ZERO;
        for (StockEntity stock : stockService.lambdaQuery()
                .eq(StockEntity::getAreaId, id)
                .select(StockEntity::getTotal)
                .list()) {
            if (stock.getTotal() != null) {
                stockNum = stockNum.add(stock.getTotal());
            }
        }
        result.put("stockNum", stockNum);
        return success(result);
    }

    @Operation(summary = "新增库区")
    @PostMapping
    public R<AreaEntity> save(@RequestBody @Validated(Save.class) AreaEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        if (data.getIncludedNum() == null) {
            data.setIncludedNum(0);
        }
        areaService.save(data);
        adjustWarehouseCount(data.getWarehouseId(), 1);
        return success(data);
    }

    @Operation(summary = "修改库区")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) AreaEntity data) {
        AreaEntity old = areaService.getById(data.getId());
        data.setIncludedNum(null);
        areaService.updateById(data);
        if (old != null && data.getWarehouseId() != null
                && !data.getWarehouseId().equals(old.getWarehouseId())) {
            adjustWarehouseCount(old.getWarehouseId(), -1);
            adjustWarehouseCount(data.getWarehouseId(), 1);
        }
        return success();
    }

    @Operation(summary = "删除库区")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        AreaEntity area = areaService.getById(id);
        if (area == null) {
            return success();
        }
        long locationCount = locationService.lambdaQuery()
                .eq(LocationEntity::getAreaId, id).count();
        if (locationCount > 0) {
            throw new BizException("库区下还有 " + locationCount + " 个库位，不能删除");
        }
        long stockCount = stockService.lambdaQuery()
                .eq(StockEntity::getAreaId, id)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .count();
        if (stockCount > 0) {
            throw new BizException("库区下仍有库存，不能删除");
        }
        areaService.removeById(id);
        adjustWarehouseCount(area.getWarehouseId(), -1);
        return success();
    }

    private void adjustWarehouseCount(Long warehouseId, int delta) {
        if (warehouseId == null) {
            return;
        }
        warehouseService.lambdaUpdate()
                .eq(WarehouseEntity::getId, warehouseId)
                .setSql("included_num = GREATEST(COALESCE(included_num, 0) + " + delta + ", 0)")
                .update();
    }
}
