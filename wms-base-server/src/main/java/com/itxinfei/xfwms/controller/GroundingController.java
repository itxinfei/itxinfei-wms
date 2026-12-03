package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.GroundingMapper;
import com.itxinfei.xfwms.dao.ReceiptMapper;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.GroundingEntity;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.OwnerEntity;
import com.itxinfei.xfwms.entity.OwnerLocationEntity;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.GroundingService;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.InboundTaskMirrorService;
import com.itxinfei.xfwms.service.LocationService;
import com.itxinfei.xfwms.service.OwnerService;
import com.itxinfei.xfwms.service.OwnerLocationService;
import com.itxinfei.xfwms.service.ReceiptService;
import com.itxinfei.xfwms.service.StockRecordService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

    private static final String PUTAWAY_MERGE = "MERGE";
    private static final String PUTAWAY_EMPTY = "EMPTY";
    private static final String PUTAWAY_CAPACITY = "CAPACITY";

    private final GroundingService groundingService;
    private final GroundingMapper groundingMapper;
    private final ReceiptService receiptService;
    private final ReceiptMapper receiptMapper;
    private final LocationService locationService;
    private final StockService stockService;
    private final StockMapper stockMapper;
    private final StockRecordService stockRecordService;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;
    private final OwnerLocationService ownerLocationService;
    private final AreaService areaService;
    private final InboundTaskMirrorService mirrorService;
    private final GoodsService goodsService;

    public GroundingController(GroundingService groundingService,
                              GroundingMapper groundingMapper,
                              ReceiptService receiptService,
                              ReceiptMapper receiptMapper,
                              LocationService locationService,
                              StockService stockService,
                              StockMapper stockMapper,
                              StockRecordService stockRecordService,
                              WarehouseService warehouseService,
                              OwnerService ownerService,
                              OwnerLocationService ownerLocationService,
                              AreaService areaService,
                              InboundTaskMirrorService mirrorService,
                              GoodsService goodsService) {
        this.groundingService = groundingService;
        this.groundingMapper = groundingMapper;
        this.receiptService = receiptService;
        this.receiptMapper = receiptMapper;
        this.locationService = locationService;
        this.stockService = stockService;
        this.stockMapper = stockMapper;
        this.stockRecordService = stockRecordService;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
        this.ownerLocationService = ownerLocationService;
        this.areaService = areaService;
        this.mirrorService = mirrorService;
        this.goodsService = goodsService;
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
        return success(requireFound(groundingService.getById(id)));
    }

    @Operation(summary = "推荐上架库位")
    @GetMapping("/recommend")
    public R<List<Map<String, Object>>> recommend(@RequestParam Long receiptId,
                                                  @RequestParam Long goodsId,
                                                  @RequestParam(required = false) Integer num) {
        ReceiptEntity receipt = receiptService.getById(receiptId);
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        int qty = num == null || num <= 0 ? 0 : num;
        GoodsEntity goods = goodsService.getById(goodsId);
        if (goods == null) {
            throw new BizException("货品不存在");
        }
        if (isColdGoods(goods) && !isColdWarehouse(receipt.getWarehouseId())) {
            return success(List.of());
        }
        List<LocationEntity> locations = locationService.lambdaQuery()
                .eq(LocationEntity::getWarehouseId, receipt.getWarehouseId())
                .in(LocationEntity::getStatus, 1, 2)
                .list();
        if (locations.isEmpty()) {
            return success(List.of());
        }
        // 只推荐货主已授权的库位；没配授权则不推荐，避免给出会被 2010 拦截的库位
        List<Long> authorized = ownerLocationService.lambdaQuery()
                .eq(OwnerLocationEntity::getOwnerId, receipt.getOwnerId())
                .eq(OwnerLocationEntity::getStatus, 1)
                .list().stream()
                .map(OwnerLocationEntity::getLocationId)
                .filter(java.util.Objects::nonNull)
                .toList();
        if (authorized.isEmpty()) {
            return success(List.of());
        }
        WarehouseEntity warehouse = warehouseService.getById(receipt.getWarehouseId());
        String putawayStrategy = normalizePutawayStrategy(warehouse == null ? null : warehouse.getPutawayStrategy());
        List<Map<String, Object>> result = new ArrayList<>();
        for (LocationEntity location : locations) {
            if (!authorized.contains(location.getId())) {
                continue;
            }
            AreaEntity area = location.getAreaId() == null ? null : areaService.getById(location.getAreaId());
            if (area != null && area.getStatus() != null && area.getStatus() != 1) {
                continue;
            }
            java.math.BigDecimal occupied = java.math.BigDecimal.ZERO;
            java.math.BigDecimal sameGoods = java.math.BigDecimal.ZERO;
            List<StockEntity> stocks = stockService.lambdaQuery()
                    .eq(StockEntity::getLocationId, location.getId())
                    .eq(StockEntity::getStatus, 1).list();
            for (StockEntity stock : stocks) {
                java.math.BigDecimal total = stock.getTotal() == null
                        ? java.math.BigDecimal.ZERO : stock.getTotal();
                occupied = occupied.add(total);
                if (goodsId.equals(stock.getGoodsId())) {
                    sameGoods = sameGoods.add(total);
                }
            }
            int freeCapacity = location.getMaxNum() == null || location.getMaxNum() <= 0
                    ? Integer.MAX_VALUE
                    : location.getMaxNum() - occupied.intValue();
            if (qty > 0 && freeCapacity < qty) {
                continue;
            }
            if (!withinCapacity(location, goods, qty, stocks)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("locationId", location.getId());
            item.put("locationCode", location.getCode());
            item.put("locationName", location.getName());
            item.put("warehouseId", location.getWarehouseId());
            item.put("areaId", location.getAreaId());
            item.put("areaName", area == null ? null : area.getName());
            item.put("freeCapacity", freeCapacity == Integer.MAX_VALUE ? -1 : freeCapacity);
            item.put("sameGoodsQty", sameGoods);
            item.put("reason", putawayReason(putawayStrategy, sameGoods, freeCapacity));
            result.add(item);
        }
        result.sort((a, b) -> comparePutaway(a, b, putawayStrategy));
        return success(result.stream().limit(10).toList());
    }

    private static String normalizePutawayStrategy(String value) {
        if (value == null || value.isBlank()) {
            return PUTAWAY_MERGE;
        }
        String strategy = value.trim().toUpperCase(java.util.Locale.ROOT);
        return PUTAWAY_EMPTY.equals(strategy) || PUTAWAY_CAPACITY.equals(strategy) ? strategy : PUTAWAY_MERGE;
    }

    private static String putawayReason(String strategy, java.math.BigDecimal sameGoods, int freeCapacity) {
        if (PUTAWAY_CAPACITY.equals(strategy)) {
            return freeCapacity == Integer.MAX_VALUE ? "容量优先，库位不限量" : "容量优先，剩余 " + freeCapacity;
        }
        if (PUTAWAY_EMPTY.equals(strategy)) {
            return sameGoods.signum() > 0 ? "已有库存，补位存放" : "空库位优先，避免混放";
        }
        return sameGoods.signum() > 0 ? "同货品合并，减少搬运" : "空闲库位，容量满足";
    }

    private static int comparePutaway(Map<String, Object> a, Map<String, Object> b, String strategy) {
        int aSame = ((java.math.BigDecimal) a.get("sameGoodsQty")).signum() > 0 ? 1 : 0;
        int bSame = ((java.math.BigDecimal) b.get("sameGoodsQty")).signum() > 0 ? 1 : 0;
        int aFree = capacityRank((Integer) a.get("freeCapacity"));
        int bFree = capacityRank((Integer) b.get("freeCapacity"));
        if (PUTAWAY_CAPACITY.equals(strategy)) {
            int byCapacity = Integer.compare(bFree, aFree);
            return byCapacity != 0 ? byCapacity : Integer.compare(bSame, aSame);
        }
        if (PUTAWAY_EMPTY.equals(strategy)) {
            int byEmpty = Integer.compare(aSame, bSame);
            return byEmpty != 0 ? byEmpty : Integer.compare(aFree, bFree);
        }
        int byMerge = Integer.compare(bSame, aSame);
        return byMerge != 0 ? byMerge : Integer.compare(aFree, bFree);
    }

    private static int capacityRank(Integer freeCapacity) {
        return freeCapacity == null || freeCapacity < 0 ? Integer.MAX_VALUE : freeCapacity;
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
        GoodsEntity goods = task.getGoodsId() == null ? null : goodsService.getById(task.getGoodsId());
        if (goods == null) {
            throw new BizException("上架任务缺少货品信息");
        }
        WarehouseEntity targetWarehouse = warehouseService.getById(location.getWarehouseId());
        if (isColdGoods(goods) && (targetWarehouse == null || !"LC".equals(targetWarehouse.getType()))) {
            throw new BizException("冷链货品只能上架到冷藏仓（LC）库位");
        }
        ReceiptEntity receipt = receiptService.getById(task.getReceiptId());
        if (receipt != null && receipt.getOwnerId() != null) {
            long authorized = ownerLocationService.lambdaQuery()
                    .eq(OwnerLocationEntity::getOwnerId, receipt.getOwnerId())
                    .eq(OwnerLocationEntity::getLocationId, locationId)
                    .eq(OwnerLocationEntity::getStatus, 1)
                    .count();
            if (authorized == 0) {
                throw new BizException(2010, "该货主未授权此库位，不能上架");
            }
        }
        if (task.getPlanNum() != null && task.getPlanNum() > 0) {
            List<StockEntity> stocks = stockService.lambdaQuery()
                    .eq(StockEntity::getLocationId, locationId)
                    .eq(StockEntity::getStatus, 1).list();
            if (!withinCapacity(location, goods, task.getPlanNum(), stocks)) {
                throw new BizException("库位容量不足（件数/容积/承重任一超限），不能上架");
            }
        }
        GroundingEntity update = new GroundingEntity();
        if (data.get("operatorName") != null) {
            update.setOperatorName(String.valueOf(data.get("operatorName")));
        }
        if (data.get("operatorId") != null) {
            update.setOperatorId(Long.valueOf(String.valueOf(data.get("operatorId"))));
        }
        if (groundingMapper.distributeIfAssignable(id, locationId, location.getAreaId(), LocalDateTime.now()) == 0) {
            GroundingEntity latest = groundingService.getById(id);
            if (latest != null && latest.getStatus() != null && latest.getStatus() == 1
                    && latest.getPutNum() != null && latest.getPutNum() == 0
                    && latest.getLocationId() != null && latest.getLocationId().equals(locationId)) {
                return success();
            }
            if (latest != null && latest.getStatus() != null && latest.getStatus() == 1
                    && latest.getPutNum() != null && latest.getPutNum() > 0) {
                throw new BizException("任务已开始上架，不能修改库位");
            }
            if (latest != null && latest.getStatus() != null && (latest.getStatus() == 2 || latest.getStatus() == 3)) {
                throw new BizException("任务已完成或已取消，不能分派");
            }
            throw new BizException(5001, "上架任务状态已变化，请刷新后重试");
        }
        if (update.getOperatorName() != null || update.getOperatorId() != null) {
            update.setId(id);
            groundingService.updateById(update);
        }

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
        LocationEntity location = locationService.getById(task.getLocationId());
        if (location == null) {
            throw new BizException("上架库位不存在，请重新分配库位");
        }
        ReceiptEntity receipt = receiptMapper.selectByIdForUpdate(task.getReceiptId());
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        int plan = task.getPlanNum() == null ? 0 : task.getPlanNum();
        int put = task.getPutNum() == null ? 0 : task.getPutNum();
        int num = data.get("num") == null ? plan - put : Integer.parseInt(String.valueOf(data.get("num")));
        if (num <= 0) {
            throw new BizException("上架数量必须大于 0");
        }
        int updated = groundingMapper.addPut(id, num, LocalDateTime.now(), task.getLocationId());
        if (updated == 0) {
            GroundingEntity latest = groundingService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("任务已取消");
            }
            throw new BizException(5001, "上架任务状态已变化，请刷新后重试");
        }
        GroundingEntity after = groundingService.getById(id);
        int nowPut = after == null || after.getPutNum() == null ? put + num : after.getPutNum();
        boolean finished = after != null && after.getStatus() != null && after.getStatus() == 2;

        LocationEntity locationUpdate = new LocationEntity();
        locationUpdate.setId(location.getId());
        locationUpdate.setStatus(2);
        locationService.updateById(locationUpdate);
        StockEntity pending = consumePending(task, location, num, receipt);
        increaseStock(task, location, num, receipt, pending);
        mirrorService.groundingList(task, receipt, location, num, finished ? 1 : 0);

        if (finished) {
            receiptMapper.markGroundedIfAllDone(task.getReceiptId());
            mirrorService.log(task.getReceiptId(), id, "GROUNDING", "COMPLETE", 2,
                    null, null, "上架任务完成，实上 " + nowPut + " 件");
        }
        return success();
    }

    /**
     * 上架时从“收货待上架库存”转入可用库存，避免待上架与可用重复计数。
     */
    private StockEntity consumePending(GroundingEntity task, LocationEntity location, int num, ReceiptEntity receipt) {
        String batchNo = task.getBatchNo() == null ? "" : task.getBatchNo();
        StockEntity pending = stockService.lambdaQuery()
                .eq(StockEntity::getWarehouseId, receipt.getWarehouseId())
                .eq(StockEntity::getOwnerId, receipt.getOwnerId())
                .eq(StockEntity::getGoodsId, task.getGoodsId())
                .eq(StockEntity::getBatchNo, batchNo)
                .eq(StockEntity::getStatus, 0)
                .eq(StockEntity::getLocationId, 0L)
                .one();
        if (pending == null) {
            throw new BizException("待上架库存不存在，不能完成上架");
        }
        java.math.BigDecimal qty = java.math.BigDecimal.valueOf(num);
        int updated = stockMapper.deductPending(pending.getId(), qty);
        if (updated == 0) {
            throw new BizException("待上架库存不足或已变化，请刷新后重试");
        }
        StockEntity after = stockService.getById(pending.getId());
        java.math.BigDecimal afterTotal = after == null || after.getTotal() == null
                ? java.math.BigDecimal.ZERO : after.getTotal();
        java.math.BigDecimal before = afterTotal.add(qty);

        StockRecordEntity record = new StockRecordEntity();
        record.setType("INBOUND");
        record.setWay("GROUNDING_TRANSFER");
        record.setSourceId(task.getId());
        record.setCode(task.getCode());
        record.setLocationId(location.getId());
        record.setLocationName(location.getName());
        record.setGoodsId(task.getGoodsId());
        record.setGoodsName(task.getGoodsName());
        record.setBatchNo(batchNo);
        record.setOriginal(before);
        record.setOriginalFree(java.math.BigDecimal.ZERO);
        record.setAlteration(qty.negate());
        record.setResult(afterTotal);
        record.setResultFree(java.math.BigDecimal.ZERO);
        record.setStatus(1);
        record.setRemark("待上架库存转可用");
        stockRecordService.save(record);
        return pending;
    }

    private void increaseStock(GroundingEntity task, LocationEntity location, int num, ReceiptEntity receipt,
                               StockEntity pending) {
        String batchNo = task.getBatchNo() == null ? "" : task.getBatchNo();
        java.math.BigDecimal qty = java.math.BigDecimal.valueOf(num);
        WarehouseEntity warehouse = warehouseService.getById(receipt.getWarehouseId());
        OwnerEntity owner = ownerService.getById(receipt.getOwnerId());
        AreaEntity area = location.getAreaId() == null ? null : areaService.getById(location.getAreaId());
        StockEntity stock = new StockEntity();
        stock.setId(IdWorker.getId());
        stock.setTenantId(TenantContext.require());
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
        stock.setProduceDate(pending == null ? null : pending.getProduceDate());
        stock.setExpireDate(pending == null ? null : pending.getExpireDate());
        stock.setTotal(qty);
        stock.setFrozen(java.math.BigDecimal.ZERO);
        stock.setFree(qty);
        stock.setStatus(1);
        stockMapper.upsertInboundStock(stock, qty, java.math.BigDecimal.ZERO, qty);

        StockEntity after = stockService.lambdaQuery()
                .eq(StockEntity::getWarehouseId, receipt.getWarehouseId())
                .eq(StockEntity::getOwnerId, receipt.getOwnerId())
                .eq(StockEntity::getLocationId, location.getId())
                .eq(StockEntity::getGoodsId, task.getGoodsId())
                .eq(StockEntity::getBatchNo, batchNo)
                .eq(StockEntity::getStatus, 1)
                .one();
        java.math.BigDecimal afterTotal = after == null || after.getTotal() == null
                ? qty : after.getTotal();
        java.math.BigDecimal afterFree = after == null || after.getFree() == null
                ? qty : after.getFree();
        java.math.BigDecimal before = afterTotal.subtract(qty);
        java.math.BigDecimal beforeFree = afterFree.subtract(qty);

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
        record.setOriginalFree(beforeFree);
        record.setAlteration(qty);
        record.setResult(afterTotal);
        record.setResultFree(afterFree);
        record.setStatus(1);
        stockRecordService.save(record);
    }

    private boolean isColdGoods(GoodsEntity goods) {
        String type = goods.getStorageType();
        return "COLD".equalsIgnoreCase(type) || "CHILLED".equalsIgnoreCase(type)
                || "FROZEN".equalsIgnoreCase(type);
    }

    private boolean isColdWarehouse(Long warehouseId) {
        WarehouseEntity warehouse = warehouseId == null ? null : warehouseService.getById(warehouseId);
        return warehouse != null && "LC".equals(warehouse.getType());
    }

    /**
     * 件数、容积、承重三项都校验；任一上限为空或 <=0 视为不限。
     */
    private boolean withinCapacity(LocationEntity location, GoodsEntity goods, int qty,
                                   List<StockEntity> stocks) {
        java.math.BigDecimal occupiedNum = java.math.BigDecimal.ZERO;
        java.math.BigDecimal occupiedVolume = java.math.BigDecimal.ZERO;
        java.math.BigDecimal occupiedWeight = java.math.BigDecimal.ZERO;
        for (StockEntity stock : stocks) {
            java.math.BigDecimal total = stock.getTotal() == null
                    ? java.math.BigDecimal.ZERO : stock.getTotal();
            occupiedNum = occupiedNum.add(total);
            GoodsEntity stockGoods = stock.getGoodsId() == null ? null : goodsService.getById(stock.getGoodsId());
            if (stockGoods != null) {
                if (stockGoods.getVolume() != null) {
                    occupiedVolume = occupiedVolume.add(stockGoods.getVolume().multiply(total));
                }
                if (stockGoods.getWeight() != null) {
                    occupiedWeight = occupiedWeight.add(stockGoods.getWeight().multiply(total));
                }
            }
        }
        java.math.BigDecimal add = java.math.BigDecimal.valueOf(qty);
        if (location.getMaxNum() != null && location.getMaxNum() > 0
                && occupiedNum.add(add).compareTo(java.math.BigDecimal.valueOf(location.getMaxNum())) > 0) {
            return false;
        }
        if (goods.getVolume() != null && location.getMaxVolume() != null
                && location.getMaxVolume().signum() > 0
                && occupiedVolume.add(goods.getVolume().multiply(add))
                        .compareTo(location.getMaxVolume()) > 0) {
            return false;
        }
        return goods.getWeight() == null || location.getMaxWeight() == null
                || location.getMaxWeight().signum() <= 0
                || occupiedWeight.add(goods.getWeight().multiply(add))
                        .compareTo(location.getMaxWeight()) <= 0;
    }
}
