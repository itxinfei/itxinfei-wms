package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.AreaEntity;
import com.itxinfei.wms.entity.GroundingEntity;
import com.itxinfei.wms.entity.LocationEntity;
import com.itxinfei.wms.entity.OwnerEntity;
import com.itxinfei.wms.entity.ReceiptEntity;
import com.itxinfei.wms.entity.StockEntity;
import com.itxinfei.wms.entity.StockRecordEntity;
import com.itxinfei.wms.entity.WarehouseEntity;
import com.itxinfei.wms.service.AreaService;
import com.itxinfei.wms.service.GroundingService;
import com.itxinfei.wms.service.LocationService;
import com.itxinfei.wms.service.OwnerService;
import com.itxinfei.wms.service.ReceiptService;
import com.itxinfei.wms.service.StockRecordService;
import com.itxinfei.wms.service.StockService;
import com.itxinfei.wms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 上架任务
 */
@Slf4j
@RestController
@RequestMapping("/grounding")
@Tag(name = "上架任务")
public class GroundingController extends BaseController {

    private final GroundingService groundingService;
    private final ReceiptService receiptService;
    private final LocationService locationService;
    private final StockService stockService;
    private final StockRecordService stockRecordService;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;
    private final AreaService areaService;

    public GroundingController(GroundingService groundingService,
                              ReceiptService receiptService,
                              LocationService locationService,
                              StockService stockService,
                              StockRecordService stockRecordService,
                              WarehouseService warehouseService,
                              OwnerService ownerService,
                              AreaService areaService) {
        this.groundingService = groundingService;
        this.receiptService = receiptService;
        this.locationService = locationService;
        this.stockService = stockService;
        this.stockRecordService = stockRecordService;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
        this.areaService = areaService;
    }

    @Operation(summary = "分页查询上架任务")
    @GetMapping("/page")
    public R<IPage<GroundingEntity>> page(@RequestParam Map<String, Object> data) {
        Page<GroundingEntity> page = getPage();
        IPage<GroundingEntity> result = groundingService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询上架任务（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<GroundingEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<GroundingEntity> page = getPage();
        IPage<GroundingEntity> result = groundingService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询上架任务")
    @GetMapping("/list")
    public R<List<GroundingEntity>> list(@RequestParam Map<String, Object> data) {
        return success(groundingService.list(data));
    }

    @Operation(summary = "新增上架任务")
    @PostMapping
    public R<GroundingEntity> save(@RequestBody GroundingEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(0);
        }
        groundingService.save(data);
        return success(data);
    }

    @Operation(summary = "修改上架任务")
    @PutMapping
    public R<Void> update(@RequestBody GroundingEntity data) {
        groundingService.updateById(data);
        return success();
    }

    @Operation(summary = "删除上架任务")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        groundingService.removeById(id);
        return success();
    }

    @Operation(summary = "上架任务详情")
    @GetMapping("/{id}")
    public R<GroundingEntity> get(@PathVariable Long id) {
        return success(groundingService.getById(id));
    }

    @Operation(summary = "分配库位并开始上架")
    @PostMapping("/distribute")
    public R<Void> distribute(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        Long locationId = Long.valueOf(String.valueOf(data.get("locationId")));
        GroundingEntity task = groundingService.getById(id);
        if (task == null) {
            throw new BizException("上架任务不存在");
        }
        if (task.getStatus() != 0 && task.getStatus() != 1) {
            throw new BizException("任务已完成或已取消，不能分派");
        }
        LocationEntity location = locationService.getById(locationId);
        if (location == null) {
            throw new BizException("库位不存在");
        }
        if (location.getStatus() != null && location.getStatus() == 0) {
            throw new BizException("库位已禁用，不能上架");
        }
        if (location.getStatus() != null && location.getStatus() == 3) {
            throw new BizException("库位已锁定，不能上架");
        }
        if (location.getMaxNum() != null && location.getMaxNum() > 0 && task.getPlanNum() != null) {
            java.math.BigDecimal occupied = java.math.BigDecimal.ZERO;
            for (StockEntity stock : stockService.lambdaQuery()
                    .eq(StockEntity::getLocationId, locationId)
                    .eq(StockEntity::getStatus, 1).list()) {
                occupied = occupied.add(stock.getTotal() == null ? java.math.BigDecimal.ZERO : stock.getTotal());
            }
            if (occupied.add(java.math.BigDecimal.valueOf(task.getPlanNum())).compareTo(java.math.BigDecimal.valueOf(location.getMaxNum())) > 0) {
                throw new BizException("库位容量不足，最大件数 " + location.getMaxNum() + "，当前已占 " + occupied.stripTrailingZeros().toPlainString());
            }
        }
        GroundingEntity update = new GroundingEntity();
        update.setId(id);
        update.setLocationId(locationId);
        update.setAreaId(location.getAreaId());
        update.setStatus(1);
        if (task.getStartTime() == null) {
            update.setStartTime(LocalDateTime.now());
        }
        if (data.get("operatorName") != null) {
            update.setOperatorName(String.valueOf(data.get("operatorName")));
        }
        if (data.get("operatorId") != null) {
            update.setOperatorId(Long.valueOf(String.valueOf(data.get("operatorId"))));
        }
        groundingService.updateById(update);

        ReceiptEntity receipt = receiptService.getById(task.getReceiptId());
        if (receipt != null && receipt.getStatus() == 4) {
            ReceiptEntity receiptUpdate = new ReceiptEntity();
            receiptUpdate.setId(receipt.getId());
            receiptUpdate.setStatus(5);
            receiptService.updateById(receiptUpdate);
        }
        return success();
    }

    @Operation(summary = "完成上架")
    @PostMapping("/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> complete(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        GroundingEntity task = groundingService.getById(id);
        if (task == null) {
            throw new BizException("上架任务不存在");
        }
        if (task.getStatus() == 3) {
            throw new BizException("任务已取消");
        }
        if (task.getStatus() == 2) {
            return success();
        }
        if (task.getLocationId() == null) {
            throw new BizException("请先分配库位");
        }
        int plan = task.getPlanNum() == null ? 0 : task.getPlanNum();
        int put = task.getPutNum() == null ? 0 : task.getPutNum();
        int num = data.get("num") == null ? plan - put : Integer.parseInt(String.valueOf(data.get("num")));
        if (num <= 0) {
            throw new BizException("上架数量必须大于 0");
        }
        if (put + num > plan) {
            throw new BizException("上架数量超过待上架数量");
        }
        int nowPut = put + num;
        GroundingEntity update = new GroundingEntity();
        update.setId(id);
        update.setPutNum(nowPut);
        if (nowPut >= plan) {
            update.setStatus(2);
            update.setEndTime(LocalDateTime.now());
        }
        groundingService.updateById(update);

        LocationEntity location = locationService.getById(task.getLocationId());
        if (location != null) {
            LocationEntity locationUpdate = new LocationEntity();
            locationUpdate.setId(location.getId());
            locationUpdate.setStatus(2);
            locationService.updateById(locationUpdate);
            increaseStock(task, location, num);
        }

        if (nowPut >= plan) {
            long unfinished = groundingService.lambdaQuery()
                    .eq(GroundingEntity::getReceiptId, task.getReceiptId())
                    .ne(GroundingEntity::getStatus, 2)
                    .count();
            if (unfinished == 0) {
                ReceiptEntity receiptUpdate = new ReceiptEntity();
                receiptUpdate.setId(task.getReceiptId());
                receiptUpdate.setStatus(6);
                receiptService.updateById(receiptUpdate);
            }
        }
        return success();
    }

    private void increaseStock(GroundingEntity task, LocationEntity location, int num) {
        ReceiptEntity receipt = receiptService.getById(task.getReceiptId());
        if (receipt == null) {
            return;
        }
        String batchNo = task.getBatchNo() == null ? "" : task.getBatchNo();
        StockEntity stock = stockService.lambdaQuery()
                .eq(StockEntity::getWarehouseId, receipt.getWarehouseId())
                .eq(StockEntity::getOwnerId, receipt.getOwnerId())
                .eq(StockEntity::getLocationId, location.getId())
                .eq(StockEntity::getGoodsId, task.getGoodsId())
                .eq(StockEntity::getBatchNo, batchNo)
                .eq(StockEntity::getStatus, 1)
                .one();
        java.math.BigDecimal qty = java.math.BigDecimal.valueOf(num);
        java.math.BigDecimal before = java.math.BigDecimal.ZERO;
        WarehouseEntity warehouse = warehouseService.getById(receipt.getWarehouseId());
        OwnerEntity owner = ownerService.getById(receipt.getOwnerId());
        AreaEntity area = location.getAreaId() == null ? null : areaService.getById(location.getAreaId());
        if (stock == null) {
            stock = new StockEntity();
            stock.setWarehouseId(receipt.getWarehouseId());
            stock.setWarehouseName(warehouse == null ? null : warehouse.getName());
            stock.setAreaId(location.getAreaId());
            stock.setAreaName(area == null ? null : area.getName());
            stock.setLocationId(location.getId());
            stock.setLocationCode(location.getCode());
            stock.setLocationName(location.getName());
            stock.setOwnerId(receipt.getOwnerId());
            stock.setOwnerName(owner == null ? null : owner.getName());
            stock.setOwnerCode(owner == null ? null : owner.getCode());
            stock.setGoodsId(task.getGoodsId());
            stock.setGoodsCode(task.getGoodsCode());
            stock.setGoodsName(task.getGoodsName());
            stock.setBatchNo(batchNo);
            stock.setTotal(qty);
            stock.setFrozen(java.math.BigDecimal.ZERO);
            stock.setFree(qty);
            stock.setStatus(1);
            stockService.save(stock);
        } else {
            before = stock.getTotal() == null ? java.math.BigDecimal.ZERO : stock.getTotal();
            StockEntity update = new StockEntity();
            update.setId(stock.getId());
            update.setTotal(before.add(qty));
            update.setFree((stock.getFree() == null ? java.math.BigDecimal.ZERO : stock.getFree()).add(qty));
            stockService.updateById(update);
        }
        StockRecordEntity record = new StockRecordEntity();
        record.setType("INBOUND");
        record.setWay("GROUNDING");
        record.setSourceId(task.getId());
        record.setCode(task.getCode());
        record.setLocationId(location.getId());
        record.setLocationName(location.getName());
        record.setGoodsId(task.getGoodsId());
        record.setGoodsName(task.getGoodsName());
        record.setBatchNo(batchNo);
        record.setOriginal(before);
        record.setOriginalFree(before);
        record.setAlteration(qty);
        record.setResult(before.add(qty));
        record.setResultFree(before.add(qty));
        record.setStatus(1);
        stockRecordService.save(record);
    }
}
