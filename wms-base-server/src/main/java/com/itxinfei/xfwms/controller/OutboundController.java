package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.dto.OutboundSaveDTO;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.factory.CodeFactory;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 出库单：建单、取消、生成拣货任务。
 */
@Slf4j
@RestController
@RequestMapping("/outbound")
@Tag(name = "出库单")
public class OutboundController extends BaseController {

    private final OutboundService outboundService;
    private final OutboundListService outboundListService;
    private final PickingService pickingService;
    private final HandoverService handoverService;
    private final StockService stockService;
    private final StockRecordService stockRecordService;
    private final StockMapper stockMapper;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;
    private final CarrierService carrierService;
    private final GoodsService goodsService;
    private final GoodsTypeService goodsTypeService;
    private final CodeFactory codeFactory;
    private final LocationLockService locationLockService;
    private final OutboundTaskMirrorService mirrorService;
    private final ShortageService shortageService;
    private final DocumentStageService documentStageService;

    @Value("${outbound.allow-short:false}")
    private boolean allowShort;

    public OutboundController(OutboundService outboundService, OutboundListService outboundListService,
                              PickingService pickingService, HandoverService handoverService,
                              StockService stockService, StockRecordService stockRecordService,
                              StockMapper stockMapper, WarehouseService warehouseService,
                              OwnerService ownerService, CarrierService carrierService, GoodsService goodsService,
                              GoodsTypeService goodsTypeService,
                              CodeFactory codeFactory, LocationLockService locationLockService,
                              OutboundTaskMirrorService mirrorService, ShortageService shortageService,
                              DocumentStageService documentStageService) {
        this.outboundService = outboundService;
        this.outboundListService = outboundListService;
        this.pickingService = pickingService;
        this.handoverService = handoverService;
        this.stockService = stockService;
        this.stockRecordService = stockRecordService;
        this.stockMapper = stockMapper;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
        this.carrierService = carrierService;
        this.goodsService = goodsService;
        this.goodsTypeService = goodsTypeService;
        this.codeFactory = codeFactory;
        this.locationLockService = locationLockService;
        this.mirrorService = mirrorService;
        this.shortageService = shortageService;
        this.documentStageService = documentStageService;
    }

    @Operation(summary = "出库单阶段数量摘要")
    @GetMapping("/status")
    public R<Map<String, Long>> status(@RequestParam(required = false) String code,
                                       @RequestParam(required = false) String ownerName) {
        return success(documentStageService.outboundStatus(code, ownerName));
    }

    @Operation(summary = "分页查询出库单")
    @GetMapping("/page")
    public R<IPage<OutboundEntity>> page(@RequestParam Map<String, Object> data) {
        Page<OutboundEntity> page = getPage();
        IPage<OutboundEntity> result = outboundService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询出库单（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<OutboundEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<OutboundEntity> page = getPage();
        IPage<OutboundEntity> result = outboundService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询出库单")
    @GetMapping("/list")
    public R<List<OutboundEntity>> list(@RequestParam Map<String, Object> data) {
        return success(outboundService.list(data));
    }

    @Operation(summary = "出库单详情")
    @GetMapping("/{id}")
    public R<OutboundEntity> get(@PathVariable Long id) {
        return success(requireFound(outboundService.getById(id)));
    }

    @Operation(summary = "出库单详情（含明细）")
    @GetMapping("/detail/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        OutboundEntity header = outboundService.getById(id);
        if (header == null) {
            throw new com.itxinfei.xfwms.common.base.NotFoundException("出库单不存在");
        }
        List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                .eq(OutboundListEntity::getMasterId, id).list();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", header);
        result.put("idList", lists);
        result.put("lists", lists);
        result.put("stages", buildStages(header));
        return success(result);
    }

    @Operation(summary = "新增出库单")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<OutboundEntity> save(@RequestBody OutboundSaveDTO data) {
        if (data.getCode() == null || data.getCode().isBlank()) {
            data.setCode(codeFactory.nextCode(CodeConstant.OUTBOUND));
        }
        data.setStatus(1);
        data.setWaveStatus(0);
        fillNames(data);
        if (data.getGoodsNum() == null) {
            data.setGoodsNum(BigDecimal.ZERO);
        }
        if (data.getGoodsTotal() == null) {
            data.setGoodsTotal(BigDecimal.ZERO);
        }
        outboundService.save(data);
        List<OutboundListEntity> details = detailsOf(data);
        if (!details.isEmpty()) {
            saveDetails(data, details);
        }
        return success(data);
    }

    @Operation(summary = "修改出库单")
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> update(@RequestBody OutboundSaveDTO data) {
        OutboundEntity outbound = outboundService.getById(data.getId());
        if (outbound == null) {
            throw new BizException("出库单不存在");
        }
        if (outbound.getStatus() != 1) {
            throw new BizException("仅新建状态可修改");
        }
        fillNames(data);
        outboundService.updateById(data);
        List<OutboundListEntity> details = detailsOf(data);
        if (!details.isEmpty()) {
            outboundListService.lambdaUpdate().eq(OutboundListEntity::getMasterId, data.getId()).remove();
            saveDetails(data, details);
        }
        return success();
    }

    @Operation(summary = "删除出库单")
    @DeleteMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@RequestParam Long id) {
        OutboundEntity outbound = outboundService.getById(id);
        if (outbound == null) {
            return success();
        }
        if (outbound.getStatus() != 1 && outbound.getStatus() != 3) {
            throw new BizException("已开始作业的出库单不能删除");
        }
        outboundListService.lambdaUpdate().eq(OutboundListEntity::getMasterId, id).remove();
        outboundService.removeById(id);
        return success();
    }

    @Operation(summary = "取消出库单并释放锁定库存")
    @PutMapping("/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        OutboundEntity outbound = outboundService.getById(id);
        if (outbound == null) {
            throw new BizException("出库单不存在");
        }
        if (outbound.getStatus() != null && outbound.getStatus() == 3) {
            return success();
        }
        if (outbound.getStatus() != 1 && outbound.getStatus() != 2) {
            throw new BizException("已开始拣货或已完成的出库单不能取消");
        }
        boolean cancelled = outboundService.lambdaUpdate()
                .eq(OutboundEntity::getId, id)
                .in(OutboundEntity::getStatus, 1, 2)
                .set(OutboundEntity::getStatus, 3)
                .set(OutboundEntity::getCancelReason,
                        data.get("reason") == null ? "手工取消" : String.valueOf(data.get("reason")))
                .set(OutboundEntity::getCancelTime, LocalDateTime.now())
                .update();
        if (!cancelled) {
            OutboundEntity latest = outboundService.getById(id);
            if (latest != null && latest.getStatus() == 3) {
                return success();
            }
            throw new BizException("出库单状态已变化，请刷新后重试");
        }
        if (outbound.getStatus() == 2) {
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, id).list();
            for (OutboundListEntity item : lists) {
                if (item.getStockId() != null) {
                    stockMapper.unfreeze(item.getStockId(), item.getOutboundNum());
                }
            }
            pickingService.lambdaUpdate().eq(PickingEntity::getMasterId, id)
                    .ne(PickingEntity::getStatus, 2).set(PickingEntity::getStatus, 3).update();
            handoverService.lambdaUpdate().eq(HandoverEntity::getMasterId, id)
                    .ne(HandoverEntity::getStatus, 2).set(HandoverEntity::getStatus, 3).update();
        }
        return success();
    }

    @Operation(summary = "生成拣货任务并锁定库存")
    @PostMapping("/picking")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> picking(@RequestBody Object body) {
        List<Long> ids = parseIds(body);
        List<String> codes = new ArrayList<>();
        for (Long id : ids) {
            codes.add(createPicking(id));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("results", codes);
        result.put("ids", ids);
        return success(result);
    }

    private String createPicking(Long id) {
        OutboundEntity outbound = outboundService.getById(id);
        if (outbound == null) {
            throw new BizException("出库单不存在：" + id);
        }
        if (outbound.getStatus() == 2) {
            PickingEntity existing = pickingService.lambdaQuery()
                    .eq(PickingEntity::getMasterId, id).one();
            if (existing != null) {
                return existing.getCode();
            }
            throw new BizException(5001, "出库单已进入拣货但未找到拣货任务，请刷新后重试");
        }
        if (outbound.getStatus() == 3) {
            throw new BizException("出库单已取消，不能生成拣货任务：" + outbound.getCode());
        }
        if (outbound.getStatus() != 1) {
            throw new BizException("仅新建状态可生成拣货任务：" + outbound.getCode());
        }
        boolean claimed = outboundService.lambdaUpdate()
                .eq(OutboundEntity::getId, id)
                .eq(OutboundEntity::getStatus, 1)
                .set(OutboundEntity::getStatus, 2)
                .set(OutboundEntity::getWaveStatus, 1)
                .update();
        if (!claimed) {
            OutboundEntity latest = outboundService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                PickingEntity existing = pickingService.lambdaQuery()
                        .eq(PickingEntity::getMasterId, id).one();
                if (existing != null) {
                    return existing.getCode();
                }
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("出库单已取消，不能生成拣货任务：" + outbound.getCode());
            }
            throw new BizException(5001, "出库单状态已变化，请刷新后重试：" + outbound.getCode());
        }
        List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                .eq(OutboundListEntity::getMasterId, id).list();
        if (lists.isEmpty()) {
            throw new BizException("出库单没有明细：" + outbound.getCode());
        }
        BigDecimal total = BigDecimal.ZERO;
        List<OutboundTaskMirrorService.Allocation> allocations = new ArrayList<>();
        OwnerEntity owner = outbound.getOwnerId() == null ? null : ownerService.getById(outbound.getOwnerId());
        Map<Long, Boolean> fifoByGoods = new HashMap<>();
        for (OutboundListEntity item : lists) {
            BigDecimal need = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
            if (need.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            boolean fifo = fifoByGoods.computeIfAbsent(item.getGoodsId(), goodsId -> resolveFifo(goodsId, owner));
            // 策略优先级：货品类别 > 货主 > 默认 FEFO；FIFO 按入库时间，FEFO 按效期升序（空效期最后）
            List<StockEntity> stocks = stockService.lambdaQuery()
                    .eq(StockEntity::getWarehouseId, outbound.getWarehouseId())
                    .eq(StockEntity::getOwnerId, outbound.getOwnerId())
                    .eq(StockEntity::getGoodsId, item.getGoodsId())
                    .eq(item.getBatchNo() != null && !item.getBatchNo().isBlank(),
                            StockEntity::getBatchNo,
                            item.getBatchNo() == null ? null : item.getBatchNo().trim())
                    .eq(StockEntity::getStatus, 1)
                    .gt(StockEntity::getFree, BigDecimal.ZERO)
                    .list();
            Comparator<StockEntity> comparator = Comparator
                    .comparing(StockEntity::getCreateTime,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(StockEntity::getId);
            if (!fifo) {
                comparator = Comparator
                        .comparing(StockEntity::getExpireDate,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(StockEntity::getCreateTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(StockEntity::getId);
            }
            stocks.sort(comparator);
            if (stocks.isEmpty()) {
                if (!allowShort) {
                    throw new BizException(5002, "库存不足：" + item.getGoodsName() + " 需要 " + need.stripTrailingZeros().toPlainString());
                }
                OutboundListEntity empty = new OutboundListEntity();
                empty.setId(item.getId());
                empty.setOutboundNum(BigDecimal.ZERO);
                empty.setPickingNum(BigDecimal.ZERO);
                empty.setDifferenceNum(BigDecimal.ZERO);
                empty.setStatus(1);
                empty.setRemark("库存不足，未分配；缺口 " + need.stripTrailingZeros().toPlainString());
                outboundListService.updateById(empty);
                saveShortage(outbound, item, need, need);
                continue;
            }
            BigDecimal remaining = need;
            boolean firstChunk = true;
            for (StockEntity stock : stocks) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal free = stock.getFree() == null ? BigDecimal.ZERO : stock.getFree();
                if (free.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal take = free.min(remaining);
                locationLockService.assertLocationWritable(stock.getLocationId(), "出库库存分配");
                if (stockMapper.freeze(stock.getId(), stock.getLocationId(), take) == 0) {
                    // 并发下库存已被占用，换下一行继续分配
                    continue;
                }
                if (firstChunk) {
                    OutboundListEntity update = new OutboundListEntity();
                    update.setId(item.getId());
                    update.setStockId(stock.getId());
                    update.setOutboundNum(take);
                    update.setPickingNum(BigDecimal.ZERO);
                    update.setDifferenceNum(BigDecimal.ZERO);
                    update.setStatus(2);
                    outboundListService.updateById(update);
                    firstChunk = false;
                    allocations.add(new OutboundTaskMirrorService.Allocation(item.getId(), stock.getId(),
                            stock.getLocationId(), stock.getLocationCode(), item.getGoodsId(),
                            item.getGoodsCode(), item.getGoodsName(), stock.getBatchNo(), take));
                } else {
                    OutboundListEntity split = new OutboundListEntity();
                    split.setMasterId(item.getMasterId());
                    split.setGoodsId(item.getGoodsId());
                    split.setGoodsCode(item.getGoodsCode());
                    split.setGoodsName(item.getGoodsName());
                    split.setOutboundNum(take);
                    split.setPickingNum(BigDecimal.ZERO);
                    split.setDifferenceNum(BigDecimal.ZERO);
                    split.setStockId(stock.getId());
                    split.setStatus(2);
                    split.setRemark("库存分配拆分");
                    outboundListService.save(split);
                    allocations.add(new OutboundTaskMirrorService.Allocation(split.getId(), stock.getId(),
                            stock.getLocationId(), stock.getLocationCode(), item.getGoodsId(),
                            item.getGoodsCode(), item.getGoodsName(), stock.getBatchNo(), take));
                }
                remaining = remaining.subtract(take);
                total = total.add(take);
            }
            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                if (!allowShort) {
                    throw new BizException(5002, "库存不足：" + item.getGoodsName()
                            + " 缺口 " + remaining.stripTrailingZeros().toPlainString());
                }
                saveShortage(outbound, item, need, remaining);
            }
        }
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("出库单没有可拣货数量：" + outbound.getCode());
        }
        PickingEntity task = new PickingEntity();
        task.setCode(codeFactory.nextCode(CodeConstant.PICKING));
        task.setMasterId(outbound.getId());
        task.setOutboundCode(outbound.getCode());
        task.setWarehouseId(outbound.getWarehouseId());
        task.setWarehouseName(outbound.getWarehouseName());
        task.setOwnerId(outbound.getOwnerId());
        task.setOwnerName(outbound.getOwnerName());
        task.setPickingNum(total);
        task.setRealNum(BigDecimal.ZERO);
        task.setDifferenceNum(BigDecimal.ZERO);
        task.setStatus(0);
        pickingService.save(task);
        mirrorService.pickingList(task, outbound, allocations);
        return task.getCode();
    }

    private void saveShortage(OutboundEntity outbound, OutboundListEntity item,
                              BigDecimal plan, BigDecimal shortage) {
        if (shortage.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        ShortageEntity record = new ShortageEntity();
        record.setMasterId(outbound.getId());
        record.setOutboundCode(outbound.getCode());
        record.setWarehouseId(outbound.getWarehouseId());
        record.setOwnerId(outbound.getOwnerId());
        record.setGoodsId(item.getGoodsId());
        record.setGoodsCode(item.getGoodsCode());
        record.setGoodsName(item.getGoodsName());
        record.setPlanNum(plan);
        record.setPickedNum(plan.subtract(shortage));
        record.setShortageNum(shortage);
        record.setStatus(0);
        record.setRemark("库存分配不足，按 outbound.allow-short 部分分配");
        shortageService.save(record);
    }

    private List<Map<String, Object>> buildStages(OutboundEntity header) {
        List<PickingEntity> pickingTasks = pickingService.lambdaQuery()
                .eq(PickingEntity::getMasterId, header.getId())
                .list();
        List<HandoverEntity> handoverTasks = handoverService.lambdaQuery()
                .eq(HandoverEntity::getMasterId, header.getId())
                .list();
        LocalDateTime pickingStart = null;
        LocalDateTime pickingEnd = null;
        for (PickingEntity task : pickingTasks) {
            if (task.getCreateTime() != null && (pickingStart == null || task.getCreateTime().isBefore(pickingStart))) {
                pickingStart = task.getCreateTime();
            }
            if (task.getCompletionTime() != null && (pickingEnd == null || task.getCompletionTime().isAfter(pickingEnd))) {
                pickingEnd = task.getCompletionTime();
            }
        }
        LocalDateTime handoverStart = null;
        LocalDateTime handoverEnd = null;
        for (HandoverEntity task : handoverTasks) {
            if (task.getCreateTime() != null && (handoverStart == null || task.getCreateTime().isBefore(handoverStart))) {
                handoverStart = task.getCreateTime();
            }
            if (task.getCompletionTime() != null && (handoverEnd == null || task.getCompletionTime().isAfter(handoverEnd))) {
                handoverEnd = task.getCompletionTime();
            }
        }
        return List.of(
                stage("新建", header.getCreateTime()),
                stage("拣货中", pickingStart),
                stage("拣货完成", pickingEnd),
                stage("交接中", handoverStart),
                stage("交接完成", handoverEnd)
        );
    }

    private Map<String, Object> stage(String label, LocalDateTime time) {
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("label", label);
        stage.put("time", time);
        return stage;
    }

    private boolean resolveFifo(Long goodsId, OwnerEntity owner) {
        GoodsEntity goods = goodsId == null ? null : goodsService.getById(goodsId);
        if (goods != null && goods.getTypeId() != null) {
            GoodsTypeEntity goodsType = goodsTypeService.getById(goods.getTypeId());
            if (goodsType != null && goodsType.getAllocationStrategy() != null
                    && !goodsType.getAllocationStrategy().isBlank()) {
                return "FIFO".equalsIgnoreCase(goodsType.getAllocationStrategy());
            }
        }
        return owner != null && "FIFO".equalsIgnoreCase(owner.getAllocationStrategy());
    }

    private List<Long> parseIds(Object body) {
        List<Long> ids = new ArrayList<>();
        if (body instanceof List<?> list) {
            for (Object item : list) {
                ids.add(Long.valueOf(String.valueOf(item)));
            }
        } else if (body instanceof Map<?, ?> map) {
            Object value = map.get("ids") != null ? map.get("ids") : map.get("id");
            if (value instanceof List<?> list) {
                for (Object item : list) {
                    ids.add(Long.valueOf(String.valueOf(item)));
                }
            } else if (value != null) {
                ids.add(Long.valueOf(String.valueOf(value)));
            }
        }
        if (ids.isEmpty()) {
            throw new BizException("请选择出库单");
        }
        return ids;
    }

    private void fillNames(OutboundSaveDTO data) {
        WarehouseEntity warehouse = data.getWarehouseId() == null ? null : warehouseService.getById(data.getWarehouseId());
        if (warehouse != null) {
            data.setWarehouseName(warehouse.getName());
        }
        OwnerEntity owner = data.getOwnerId() == null ? null : ownerService.getById(data.getOwnerId());
        if (owner != null) {
            data.setOwnerName(owner.getName());
        }
        CarrierEntity carrier = data.getCarrierId() == null ? null : carrierService.getById(data.getCarrierId());
        if (carrier != null) {
            data.setCarrierName(carrier.getName());
        }
    }

    private List<OutboundListEntity> detailsOf(OutboundSaveDTO data) {
        if (data.getLists() != null && !data.getLists().isEmpty()) {
            return data.getLists();
        }
        if (data.getIdList() != null && !data.getIdList().isEmpty()) {
            return data.getIdList();
        }
        return List.of();
    }

    private void saveDetails(OutboundSaveDTO data, List<OutboundListEntity> lists) {
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalVolume = BigDecimal.ZERO;
        for (OutboundListEntity item : lists) {
            if (item.getGoodsId() == null) {
                throw new BizException("明细行货品不能为空");
            }
            GoodsEntity goods = goodsService.getById(item.getGoodsId());
            if (goods == null) {
                throw new BizException("货品不存在：" + item.getGoodsId());
            }
            if (item.getOutboundNum() == null || item.getOutboundNum().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException("明细行出库数量必须大于 0");
            }
            item.setMasterId(data.getId());
            item.setGoodsCode(goods.getCode());
            item.setGoodsName(goods.getName());
            item.setStatus(item.getStatus() == null ? 1 : item.getStatus());
            item.setPickingNum(BigDecimal.ZERO);
            item.setDifferenceNum(BigDecimal.ZERO);
            totalQty = totalQty.add(item.getOutboundNum());
            if (goods.getVolume() != null) {
                totalVolume = totalVolume.add(goods.getVolume().multiply(item.getOutboundNum()));
            }
        }
        outboundListService.saveBatch(lists);
        OutboundEntity update = new OutboundEntity();
        update.setId(data.getId());
        update.setGoodsNum(totalQty);
        update.setVolumeTotal(totalVolume);
        outboundService.updateById(update);
        data.setGoodsNum(totalQty);
        data.setVolumeTotal(totalVolume);
    }
}
