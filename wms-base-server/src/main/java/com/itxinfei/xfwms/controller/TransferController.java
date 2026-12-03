package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.dto.TransferSaveDTO;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.OwnerEntity;
import com.itxinfei.xfwms.entity.OwnerLocationEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import com.itxinfei.xfwms.entity.TransferEntity;
import com.itxinfei.xfwms.entity.TransferItemEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.factory.CodeFactory;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.LocationLockService;
import com.itxinfei.xfwms.service.LocationService;
import com.itxinfei.xfwms.service.OwnerLocationService;
import com.itxinfei.xfwms.service.OwnerService;
import com.itxinfei.xfwms.service.StockRecordService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.TransferItemService;
import com.itxinfei.xfwms.service.TransferService;
import com.itxinfei.xfwms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 库存调拨：跨仓调拨或同仓移库，源库位扣减可用库存，目标库位增加库存，货主不变。
 */
@RestController
@RequestMapping("/transfer")
@Tag(name = "库存调拨")
public class TransferController extends BaseController {

    private final TransferService transferService;
    private final TransferItemService itemService;
    private final StockService stockService;
    private final StockRecordService stockRecordService;
    private final StockMapper stockMapper;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;
    private final GoodsService goodsService;
    private final OwnerLocationService ownerLocationService;
    private final LocationService locationService;
    private final AreaService areaService;
    private final LocationLockService locationLockService;
    private final CodeFactory codeFactory;

    public TransferController(TransferService transferService,
                              TransferItemService itemService,
                              StockService stockService,
                              StockRecordService stockRecordService,
                              StockMapper stockMapper,
                              WarehouseService warehouseService,
                              OwnerService ownerService,
                              GoodsService goodsService,
                              OwnerLocationService ownerLocationService,
                              LocationService locationService,
                              AreaService areaService,
                              LocationLockService locationLockService,
                              CodeFactory codeFactory) {
        this.transferService = transferService;
        this.itemService = itemService;
        this.stockService = stockService;
        this.stockRecordService = stockRecordService;
        this.stockMapper = stockMapper;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
        this.goodsService = goodsService;
        this.ownerLocationService = ownerLocationService;
        this.locationService = locationService;
        this.areaService = areaService;
        this.locationLockService = locationLockService;
        this.codeFactory = codeFactory;
    }

    @Operation(summary = "分页查询调拨单")
    @GetMapping("/page")
    public R<IPage<TransferEntity>> page(@RequestParam Map<String, Object> data) {
        Page<TransferEntity> page = getPage();
        IPage<TransferEntity> result = transferService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "调拨单详情")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        TransferEntity transfer = requireFound(transferService.getById(id));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", transfer);
        result.put("items", itemsOf(id));
        result.put("records", stockRecordService.lambdaQuery()
                .in(StockRecordEntity::getType, "TRANSFER", "MOVE")
                .eq(StockRecordEntity::getSourceId, id)
                .orderByAsc(StockRecordEntity::getId)
                .list());
        return success(result);
    }

    @Operation(summary = "新建调拨单")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<TransferEntity> create(@RequestBody TransferSaveDTO data) {
        if (data.getSourceWarehouseId() == null || data.getTargetWarehouseId() == null) {
            throw new BizException("源仓和目标仓不能为空");
        }
        if (data.getOwnerId() == null) {
            throw new BizException("货主不能为空");
        }
        WarehouseEntity sourceWarehouse = warehouseService.getById(data.getSourceWarehouseId());
        WarehouseEntity targetWarehouse = warehouseService.getById(data.getTargetWarehouseId());
        OwnerEntity owner = ownerService.getById(data.getOwnerId());
        if (sourceWarehouse == null || targetWarehouse == null || owner == null) {
            throw new BizException("源仓、目标仓或货主不存在");
        }
        if (sourceWarehouse.getStatus() != null && sourceWarehouse.getStatus() != 1) {
            throw new BizException("源仓已停用，不能调出");
        }
        if (targetWarehouse.getStatus() != null && targetWarehouse.getStatus() != 1) {
            throw new BizException("目标仓已停用，不能调入");
        }

        List<TransferSaveDTO.Item> itemDtos = data.getItems() == null ? List.of() : data.getItems();
        if (itemDtos.isEmpty()) {
            throw new BizException("至少需要一条调拨明细");
        }
        if (itemDtos.size() > 200) {
            throw new BizException("单张调拨单最多 200 条明细");
        }

        List<TransferItemEntity> items = new ArrayList<>();
        Set<Long> stockIds = new HashSet<>();
        BigDecimal totalQty = BigDecimal.ZERO;
        for (TransferSaveDTO.Item dto : itemDtos) {
            if (dto.getStockId() == null) {
                throw new BizException("源库存不能为空");
            }
            if (!stockIds.add(dto.getStockId())) {
                throw new BizException("同一库存不能重复调拨，拆行请先拆分库存");
            }
            BigDecimal qty = positive(dto.getPlanNum(), "调拨数量");
            StockEntity stock = stockService.getById(dto.getStockId());
            if (stock == null) {
                throw new BizException("源库存不存在：" + dto.getStockId());
            }
            if (!Objects.equals(stock.getWarehouseId(), data.getSourceWarehouseId())) {
                throw new BizException("源库存与源仓不一致：" + stock.getGoodsName());
            }
            if (!Objects.equals(stock.getOwnerId(), data.getOwnerId())) {
                throw new BizException("源库存与调拨货主不一致：" + stock.getGoodsName());
            }
            if (stock.getStatus() == null || stock.getStatus() != 1) {
                throw new BizException("源库存不是可用库存：" + stock.getGoodsName());
            }
            if (stock.getFree() == null || stock.getFree().compareTo(qty) < 0) {
                throw new BizException("源库存可用量不足：" + stock.getGoodsName());
            }
            locationLockService.assertLocationWritable(stock.getLocationId(), "调拨源库位");

            if (dto.getTargetLocationId() == null) {
                throw new BizException("目标库位不能为空");
            }
            LocationEntity targetLocation = locationService.getById(dto.getTargetLocationId());
            if (targetLocation == null) {
                throw new BizException("目标库位不存在：" + dto.getTargetLocationId());
            }
            if (!Objects.equals(targetLocation.getWarehouseId(), data.getTargetWarehouseId())) {
                throw new BizException("目标库位与目标仓不一致：" + targetLocation.getCode());
            }
            if (Objects.equals(stock.getLocationId(), targetLocation.getId())) {
                throw new BizException("目标库位不能与源库位相同：" + targetLocation.getCode());
            }
            locationLockService.assertLocationWritable(targetLocation.getId(), "调拨目标库位");
            assertOwnerAuthorized(data.getOwnerId(), targetLocation.getId());

            TransferItemEntity item = new TransferItemEntity();
            item.setStockId(stock.getId());
            item.setSourceLocationId(stock.getLocationId());
            item.setSourceLocationCode(stock.getLocationCode());
            item.setSourceLocationName(stock.getLocationName());
            item.setTargetLocationId(targetLocation.getId());
            item.setTargetLocationCode(targetLocation.getCode());
            item.setTargetLocationName(targetLocation.getName());
            item.setGoodsId(stock.getGoodsId());
            item.setGoodsCode(stock.getGoodsCode());
            item.setGoodsName(stock.getGoodsName());
            item.setBatchNo(stock.getBatchNo());
            item.setProduceDate(stock.getProduceDate());
            item.setExpireDate(stock.getExpireDate());
            item.setPlanNum(qty);
            item.setRemark(dto.getRemark());
            items.add(item);
            totalQty = totalQty.add(qty);
        }

        TransferEntity transfer = new TransferEntity();
        transfer.setCode(codeFactory.nextCode(CodeConstant.TRANSFER));
        transfer.setSourceWarehouseId(data.getSourceWarehouseId());
        transfer.setSourceWarehouseName(sourceWarehouse.getName());
        transfer.setTargetWarehouseId(data.getTargetWarehouseId());
        transfer.setTargetWarehouseName(targetWarehouse.getName());
        transfer.setOwnerId(data.getOwnerId());
        transfer.setOwnerName(owner.getName());
        transfer.setStatus(1);
        transfer.setItemNum(items.size());
        transfer.setTotalQty(totalQty);
        transfer.setRemark(data.getRemark());
        transferService.save(transfer);

        for (TransferItemEntity item : items) {
            item.setMasterId(transfer.getId());
            itemService.save(item);
        }
        return success(transfer);
    }

    @Operation(summary = "执行调拨单")
    @PutMapping("/{id}/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<TransferEntity> complete(@PathVariable Long id) {
        TransferEntity transfer = lockTransfer(id);
        if (transfer.getStatus() != null && transfer.getStatus() == 2) {
            return success(transfer);
        }
        if (transfer.getStatus() != null && transfer.getStatus() == 3) {
            throw new BizException("调拨单已取消，不能执行");
        }
        LocalDateTime completeTime = LocalDateTime.now();
        boolean claimed = transferService.lambdaUpdate()
                .eq(TransferEntity::getId, id)
                .eq(TransferEntity::getStatus, 1)
                .set(TransferEntity::getStatus, 2)
                .set(TransferEntity::getCompleteTime, completeTime)
                .update();
        if (!claimed) {
            TransferEntity current = transferService.getById(id);
            if (current != null && current.getStatus() != null && current.getStatus() == 2) {
                return success(current);
            }
            throw new BizException("调拨单状态已变化，请刷新后重试");
        }
        transfer.setStatus(2);
        transfer.setCompleteTime(completeTime);
        List<TransferItemEntity> items = itemsOf(id);
        if (items.isEmpty()) {
            throw new BizException("调拨单缺少明细");
        }
        boolean sameWarehouse = Objects.equals(transfer.getSourceWarehouseId(), transfer.getTargetWarehouseId());
        String recordType = sameWarehouse ? "MOVE" : "TRANSFER";
        String actionText = sameWarehouse ? "同仓移库" : "跨仓调拨";

        for (TransferItemEntity item : items) {
            StockEntity stock = stockService.getById(item.getStockId());
            if (stock == null) {
                throw new BizException("源库存不存在：" + item.getGoodsName());
            }
            if (!Objects.equals(stock.getWarehouseId(), transfer.getSourceWarehouseId())) {
                throw new BizException("源库存与调拨单源仓不一致：" + item.getGoodsName());
            }
            if (!Objects.equals(stock.getOwnerId(), transfer.getOwnerId())) {
                throw new BizException("源库存与调拨单货主不一致：" + item.getGoodsName());
            }
            if (stock.getStatus() == null || stock.getStatus() != 1) {
                throw new BizException("源库存不是可用库存：" + item.getGoodsName());
            }
            BigDecimal qty = item.getPlanNum();
            if (stock.getFree() == null || stock.getFree().compareTo(qty) < 0) {
                throw new BizException("源库存可用量不足：" + item.getGoodsName());
            }
            locationLockService.assertLocationWritable(stock.getLocationId(), "调拨源库位");
            BigDecimal before = nullSafe(stock.getTotal());
            BigDecimal beforeFree = nullSafe(stock.getFree());
            if (stockMapper.consumeFree(stock.getId(), stock.getLocationId(), qty) == 0) {
                throw new BizException("库存已变化或可用量不足，请刷新后重试：" + item.getGoodsName());
            }
            StockEntity after = stockService.getById(stock.getId());
            BigDecimal afterTotal = after == null ? before.subtract(qty) : nullSafe(after.getTotal());
            BigDecimal afterFree = after == null ? beforeFree.subtract(qty) : nullSafe(after.getFree());
            saveRecord(transfer, recordType, item, stock.getLocationId(), stock.getLocationName(),
                    qty.negate(), before, beforeFree, afterTotal, afterFree, actionText + "调出");

            LocationEntity targetLocation = locationService.getById(item.getTargetLocationId());
            if (targetLocation == null) {
                throw new BizException("目标库位不存在：" + item.getTargetLocationCode());
            }
            if (!Objects.equals(targetLocation.getWarehouseId(), transfer.getTargetWarehouseId())) {
                throw new BizException("目标库位与调拨单目标仓不一致：" + targetLocation.getCode());
            }
            locationLockService.assertLocationWritable(targetLocation.getId(), "调拨目标库位");
            assertOwnerAuthorized(transfer.getOwnerId(), targetLocation.getId());

            StockEntity target = new StockEntity();
            target.setId(IdWorker.getId());
            target.setTenantId(TenantContext.require());
            target.setWarehouseId(transfer.getTargetWarehouseId());
            target.setWarehouseName(transfer.getTargetWarehouseName());
            AreaEntity area = targetLocation.getAreaId() == null ? null : areaService.getById(targetLocation.getAreaId());
            target.setAreaId(targetLocation.getAreaId());
            target.setAreaName(area == null ? null : area.getName());
            target.setLocationId(targetLocation.getId());
            target.setLocationCode(targetLocation.getCode());
            target.setLocationName(targetLocation.getName());
            target.setOwnerId(transfer.getOwnerId());
            target.setOwnerCode(ownerCode(transfer.getOwnerId()));
            target.setOwnerName(transfer.getOwnerName());
            target.setGoodsId(item.getGoodsId());
            target.setGoodsCode(item.getGoodsCode());
            target.setGoodsName(item.getGoodsName());
            target.setGoodsTypeId(goodsTypeId(item.getGoodsId()));
            target.setBatchNo(item.getBatchNo() == null ? "" : item.getBatchNo());
            target.setProduceDate(item.getProduceDate());
            target.setExpireDate(item.getExpireDate());
            target.setTotal(qty);
            target.setFrozen(BigDecimal.ZERO);
            target.setManualFrozen(BigDecimal.ZERO);
            target.setFree(qty);
            target.setStatus(1);
            target.setRemark(actionText + "调入：" + transfer.getCode());
            stockMapper.upsertInboundStock(target, qty, BigDecimal.ZERO, qty);

            StockEntity afterTarget = stockService.lambdaQuery()
                    .eq(StockEntity::getWarehouseId, transfer.getTargetWarehouseId())
                    .eq(StockEntity::getOwnerId, transfer.getOwnerId())
                    .eq(StockEntity::getGoodsId, item.getGoodsId())
                    .eq(StockEntity::getBatchNo, target.getBatchNo())
                    .eq(StockEntity::getLocationId, targetLocation.getId())
                    .eq(StockEntity::getStatus, 1)
                    .one();
            BigDecimal targetTotal = afterTarget == null ? qty : nullSafe(afterTarget.getTotal());
            BigDecimal targetFree = afterTarget == null ? qty : nullSafe(afterTarget.getFree());
            saveRecord(transfer, recordType, item, targetLocation.getId(), targetLocation.getName(),
                    qty, targetTotal.subtract(qty), targetFree.subtract(qty), targetTotal, targetFree, actionText + "调入");
        }

        transfer.setStatus(2);
        transfer.setCompleteTime(completeTime);
        return success(transfer);
    }

    @Operation(summary = "取消调拨单")
    @PutMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        TransferEntity transfer = lockTransfer(id);
        if (transfer.getStatus() != null && transfer.getStatus() == 3) {
            return success();
        }
        if (transfer.getStatus() != null && transfer.getStatus() == 2) {
            throw new BizException("调拨单已完成，不能取消");
        }
        String remark = body == null || body.get("reason") == null
                ? "手工取消" : String.valueOf(body.get("reason"));
        transfer.setStatus(3);
        transfer.setRemark(transfer.getRemark() == null ? remark : transfer.getRemark() + "；取消原因：" + remark);
        transferService.updateById(transfer);
        return success();
    }

    private void assertOwnerAuthorized(Long ownerId, Long locationId) {
        long authorized = ownerLocationService.lambdaQuery()
                .eq(OwnerLocationEntity::getOwnerId, ownerId)
                .eq(OwnerLocationEntity::getLocationId, locationId)
                .eq(OwnerLocationEntity::getStatus, 1)
                .count();
        if (authorized == 0) {
            throw new BizException(2010, "该货主未授权目标库位，不能调入");
        }
    }

    private void saveRecord(TransferEntity transfer, String type, TransferItemEntity item, Long locationId,
                            String locationName, BigDecimal alteration, BigDecimal before, BigDecimal beforeFree,
                            BigDecimal after, BigDecimal afterFree, String remark) {
        StockRecordEntity record = new StockRecordEntity();
        record.setType(type);
        record.setWay(type);
        record.setSourceId(transfer.getId());
        record.setCode(transfer.getCode());
        record.setLocationId(locationId);
        record.setLocationName(locationName);
        record.setGoodsId(item.getGoodsId());
        record.setGoodsName(item.getGoodsName());
        record.setBatchNo(item.getBatchNo());
        record.setOriginal(before);
        record.setOriginalFree(beforeFree);
        record.setAlteration(alteration);
        record.setResult(after);
        record.setResultFree(afterFree);
        record.setStatus(1);
        record.setRemark(remark);
        stockRecordService.save(record);
    }

    private List<TransferItemEntity> itemsOf(Long transferId) {
        return itemService.lambdaQuery()
                .eq(TransferItemEntity::getMasterId, transferId)
                .orderByAsc(TransferItemEntity::getId)
                .list();
    }

    private BigDecimal positive(BigDecimal value, String name) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(name + "必须大于 0");
        }
        return value;
    }

    private BigDecimal nullSafe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private TransferEntity lockTransfer(Long id) {
        TransferEntity transfer = transferService.lambdaQuery()
                .eq(TransferEntity::getId, id)
                .last("FOR UPDATE")
                .one();
        return requireFound(transfer);
    }

    private TransferEntity requireFound(TransferEntity transfer) {
        if (transfer == null) {
            throw new BizException("调拨单不存在");
        }
        return transfer;
    }

    private String ownerCode(Long ownerId) {
        OwnerEntity owner = ownerService.getById(ownerId);
        return owner == null ? null : owner.getCode();
    }

    private Long goodsTypeId(Long goodsId) {
        GoodsEntity goods = goodsService.getById(goodsId);
        return goods == null ? null : goods.getTypeId();
    }
}
