package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.dto.WarehouseDTO;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.TenantQuotaService;
import com.itxinfei.xfwms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 仓库
 */
@Slf4j
@RestController
@RequestMapping("/warehouse")
@Tag(name = "仓库")
public class WarehouseController extends BaseController {

    private static final String PUTAWAY_MERGE = "MERGE";
    private static final String PUTAWAY_EMPTY = "EMPTY";
    private static final String PUTAWAY_CAPACITY = "CAPACITY";

    private final WarehouseService warehouseService;
    private final AreaService areaService;
    private final StockService stockService;
    private final TenantQuotaService tenantQuotaService;

    public WarehouseController(WarehouseService warehouseService, AreaService areaService,
                               StockService stockService, TenantQuotaService tenantQuotaService) {
        this.warehouseService = warehouseService;
        this.areaService = areaService;
        this.stockService = stockService;
        this.tenantQuotaService = tenantQuotaService;
    }

    @Operation(summary = "分页查询仓库")
    @GetMapping("/page")
    public R<IPage<WarehouseEntity>> page(@RequestParam Map<String, Object> data) {
        Page<WarehouseEntity> page = getPage();
        IPage<WarehouseEntity> result = warehouseService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询仓库")
    @GetMapping("/list")
    public R<List<WarehouseEntity>> list(@RequestParam Map<String, Object> data) {
        return success(warehouseService.list(data));
    }

    @Operation(summary = "仓库详情")
    @GetMapping("/{id}")
    public R<WarehouseEntity> get(@PathVariable Long id) {
        return success(requireFound(warehouseService.getById(id)));
    }

    @Operation(summary = "新增仓库")
    @PostMapping
    public R<WarehouseEntity> save(@RequestBody @Validated(Save.class) WarehouseDTO data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        data.setPutawayStrategy(normalizePutawayStrategy(data.getPutawayStrategy(), true));
        return success(tenantQuotaService.withWarehouseQuota(() -> {
            // 库区数量只由库区增删回写，新增仓库时忽略前端传值
            data.setIncludedNum(0);
            warehouseService.save(data);
            return data;
        }));
    }

    @Operation(summary = "修改仓库")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) WarehouseDTO data) {
        data.setPutawayStrategy(normalizePutawayStrategy(data.getPutawayStrategy(), false));
        if (data.getStatus() != null && data.getStatus() == 0) {
            long activeAreas = areaService.lambdaQuery()
                    .eq(AreaEntity::getWarehouseId, data.getId())
                    .eq(AreaEntity::getStatus, 1)
                    .count();
            if (activeAreas > 0) {
                throw new BizException(1002, "仓库下还有 " + activeAreas + " 个启用库区，不能停用");
            }
        }
        // 不允许前端直接改库区数量
        data.setIncludedNum(null);
        warehouseService.updateById(data);
        return success();
    }

    @Operation(summary = "删除仓库")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        WarehouseEntity warehouse = warehouseService.getById(id);
        if (warehouse == null) {
            return success();
        }
        long areaCount = areaService.lambdaQuery()
                .eq(AreaEntity::getWarehouseId, id)
                .count();
        if (areaCount > 0) {
            throw new BizException("仓库下还有 " + areaCount + " 个库区，请先删除库区");
        }
        long stockCount = stockService.lambdaQuery()
                .eq(StockEntity::getWarehouseId, id)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .count();
        if (stockCount > 0) {
            throw new BizException("仓库下仍有库存，不能删除");
        }
        warehouseService.removeById(id);
        return success();
    }

    /**
     * 归一化上架规则。新增时缺省为 MERGE；修改时 null 表示未传、保持原值，空串显式重置为 MERGE。
     */
    private static String normalizePutawayStrategy(String value, boolean create) {
        if (value == null) {
            return create ? PUTAWAY_MERGE : null;
        }
        String strategy = value.trim().toUpperCase(Locale.ROOT);
        if (strategy.isEmpty()) {
            return PUTAWAY_MERGE;
        }
        if (!PUTAWAY_MERGE.equals(strategy)
                && !PUTAWAY_EMPTY.equals(strategy)
                && !PUTAWAY_CAPACITY.equals(strategy)) {
            throw new BizException(1002, "上架规则只能是 MERGE、EMPTY 或 CAPACITY");
        }
        return strategy;
    }
}
