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
import com.itxinfei.xfwms.dto.ProcessSaveDTO;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.OwnerEntity;
import com.itxinfei.xfwms.entity.ProcessEntity;
import com.itxinfei.xfwms.entity.ProcessSourceEntity;
import com.itxinfei.xfwms.entity.ProcessTargetEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.factory.CodeFactory;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.LocationLockService;
import com.itxinfei.xfwms.service.LocationService;
import com.itxinfei.xfwms.service.OwnerService;
import com.itxinfei.xfwms.service.ProcessService;
import com.itxinfei.xfwms.service.ProcessSourceService;
import com.itxinfei.xfwms.service.ProcessTargetService;
import com.itxinfei.xfwms.service.StockRecordService;
import com.itxinfei.xfwms.service.StockService;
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
 * 库内加工/拆合：不经过入库、出库，直接投料转产出。
 */
@RestController
@RequestMapping("/process")
@Tag(name = "库内加工/拆合")
public class ProcessController extends BaseController {

    private final ProcessService processService;
    private final ProcessSourceService sourceService;
    private final ProcessTargetService targetService;
    private final StockService stockService;
    private final StockRecordService stockRecordService;
    private final StockMapper stockMapper;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;
    private final LocationService locationService;
    private final AreaService areaService;
    private final GoodsService goodsService;
    private final LocationLockService locationLockService;
    private final CodeFactory codeFactory;

    public ProcessController(ProcessService processService,
                             ProcessSourceService sourceService,
                             ProcessTargetService targetService,
                             StockService stockService,
                             StockRecordService stockRecordService,
                             StockMapper stockMapper,
                             WarehouseService warehouseService,
                             OwnerService ownerService,
                             LocationService locationService,
                             AreaService areaService,
                             GoodsService goodsService,
                             LocationLockService locationLockService,
                             CodeFactory codeFactory) {
        this.processService = processService;
        this.sourceService = sourceService;
        this.targetService = targetService;
        this.stockService = stockService;
        this.stockRecordService = stockRecordService;
        this.stockMapper = stockMapper;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
        this.locationService = locationService;
        this.areaService = areaService;
        this.goodsService = goodsService;
        this.locationLockService = locationLockService;
        this.codeFactory = codeFactory;
    }

    @Operation(summary = "分页查询库内加工单")
    @GetMapping("/page")
    public R<IPage<ProcessEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ProcessEntity> page = getPage();
        IPage<ProcessEntity> result = processService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "库内加工单详情")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        ProcessEntity process = requireFound(processService.getById(id));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", process);
        result.put("sources", sourcesOf(id));
        result.put("targets", targetsOf(id));
        result.put("records", stockRecordService.lambdaQuery()
                .eq(StockRecordEntity::getType, "PROCESS")
                .eq(StockRecordEntity::getSourceId, id)
                .orderByAsc(StockRecordEntity::getId)
                .list());
        return success(result);
    }

    @Operation(summary = "新建库内加工单")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<ProcessEntity> create(@RequestBody ProcessSaveDTO data) {
        if (data.getType() == null || data.getType() < 1 || data.getType() > 3) {
            throw new BizException("加工类型只能是加工、拆分、合并");
        }
        if (data.getWarehouseId() == null) {
            throw new BizException("仓库不能为空");
        }
        if (data.getOwnerId() == null) {
            throw new BizException("货主不能为空");
        }
        WarehouseEntity warehouse = warehouseService.getById(data.getWarehouseId());
        OwnerEntity owner = ownerService.getById(data.getOwnerId());
        if (warehouse == null || owner == null) {
            throw new BizException("仓库或货主不存在");
        }
        List<ProcessSaveDTO.Source> sourceDtos = data.getSources() == null ? List.of() : data.getSources();
        List<ProcessSaveDTO.Target> targetDtos = data.getTargets() == null ? List.of() : data.getTargets();
        validateShape(data.getType(), sourceDtos, targetDtos);

        List<ProcessSourceEntity> sources = new ArrayList<>();
        Set<Long> stockIds = new HashSet<>();
        BigDecimal sourceQty = BigDecimal.ZERO;
        for (ProcessSaveDTO.Source dto : sourceDtos) {
            if (dto.getStockId() == null) {
                throw new BizException("投料库存不能为空");
            }
            if (!stockIds.add(dto.getStockId())) {
                throw new BizException("同一库存不能重复投料");
            }
            BigDecimal qty = positive(dto.getPlanNum(), "投料数量");
            StockEntity stock = stockService.getById(dto.getStockId());
            if (stock == null) {
                throw new BizException("投料库存不存在：" + dto.getStockId());
            }
            assertScope(processWarehouseId(data), processOwnerId(data), stock);
            if (stock.getStatus() == null || stock.getStatus() != 1) {
                throw new BizException("投料库存不是可用库存：" + stock.getGoodsName());
            }
            if (stock.getFree() == null || stock.getFree().compareTo(qty) < 0) {
                throw new BizException("投料库存可用量不足：" + stock.getGoodsName());
            }
            locationLockService.assertLocationWritable(stock.getLocationId(), "库内加工投料");
            ProcessSourceEntity source = new ProcessSourceEntity();
            source.setStockId(stock.getId());
            source.setLocationId(stock.getLocationId());
            source.setLocationCode(stock.getLocationCode());
            source.setLocationName(stock.getLocationName());
            source.setGoodsId(stock.getGoodsId());
            source.setGoodsCode(stock.getGoodsCode());
            source.setGoodsName(stock.getGoodsName());
            source.setBatchNo(stock.getBatchNo());
            source.setPlanNum(qty);
            source.setRemark(dto.getRemark());
            sources.add(source);
            sourceQty = sourceQty.add(qty);
        }

        List<ProcessTargetEntity> targets = new ArrayList<>();
        Set<String> targetKeys = new HashSet<>();
        BigDecimal targetQty = BigDecimal.ZERO;
        for (ProcessSaveDTO.Target dto : targetDtos) {
            if (dto.getLocationId() == null) {
                throw new BizException("产出库位不能为空");
            }
            if (dto.getGoodsId() == null) {
                throw new BizException("产出货品不能为空");
            }
            BigDecimal qty = positive(dto.getPlanNum(), "产出数量");
            LocationEntity location = locationService.getById(dto.getLocationId());
            GoodsEntity goods = goodsService.getById(dto.getGoodsId());
            if (location == null || goods == null) {
                throw new BizException("产出库位或货品不存在");
            }
            if (!Objects.equals(location.getWarehouseId(), data.getWarehouseId())) {
                throw new BizException("产出库位与加工单仓库不一致：" + location.getCode());
            }
            locationLockService.assertLocationWritable(location.getId(), "库内加工产出");
            String batchNo = dto.getBatchNo() == null ? "" : dto.getBatchNo().trim();
            String key = location.getId() + "|" + goods.getId() + "|" + batchNo;
            if (!targetKeys.add(key)) {
                throw new BizException("同一库位、货品、批次不能重复产出");
            }
            ProcessTargetEntity target = new ProcessTargetEntity();
            target.setLocationId(location.getId());
            target.setLocationCode(location.getCode());
            target.setLocationName(location.getName());
            target.setGoodsId(goods.getId());
            target.setGoodsCode(goods.getCode());
            target.setGoodsName(goods.getName());
            target.setBatchNo(batchNo);
            target.setProduceDate(dto.getProduceDate());
            target.setExpireDate(dto.getExpireDate());
            target.setPlanNum(qty);
            target.setRemark(dto.getRemark());
            targets.add(target);
            targetQty = targetQty.add(qty);
        }

        ProcessEntity process = new ProcessEntity();
        process.setCode(codeFactory.nextCode(CodeConstant.PROCESS));
        process.setType(data.getType());
        process.setWarehouseId(data.getWarehouseId());
        process.setWarehouseName(warehouse.getName());
        process.setOwnerId(data.getOwnerId());
        process.setOwnerName(owner.getName());
        process.setStatus(1);
        process.setSourceNum(sources.size());
        process.setTargetNum(targets.size());
        process.setSourceQty(sourceQty);
        process.setTargetQty(targetQty);
        process.setRemark(data.getRemark());
        processService.save(process);

        for (ProcessSourceEntity source : sources) {
            source.setMasterId(process.getId());
            sourceService.save(source);
        }
        for (ProcessTargetEntity target : targets) {
            target.setMasterId(process.getId());
            targetService.save(target);
        }
        return success(process);
    }

    @Operation(summary = "执行库内加工单")
    @PutMapping("/{id}/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<ProcessEntity> complete(@PathVariable Long id) {
        ProcessEntity process = requireFound(processService.getById(id));
        if (process.getStatus() != null && process.getStatus() == 2) {
            return success(process);
        }
        if (process.getStatus() != null && process.getStatus() == 3) {
            throw new BizException("加工单已取消，不能执行");
        }
        List<ProcessSourceEntity> sources = sourcesOf(id);
        List<ProcessTargetEntity> targets = targetsOf(id);
        if (sources.isEmpty() || targets.isEmpty()) {
            throw new BizException("加工单缺少投料或产出明细");
        }

        for (ProcessSourceEntity source : sources) {
            StockEntity stock = stockService.getById(source.getStockId());
            if (stock == null) {
                throw new BizException("投料库存不存在：" + source.getGoodsName());
            }
            assertScope(process.getWarehouseId(), process.getOwnerId(), stock);
            if (stock.getStatus() == null || stock.getStatus() != 1) {
                throw new BizException("投料库存不是可用库存：" + stock.getGoodsName());
            }
            BigDecimal qty = source.getPlanNum();
            if (stock.getFree() == null || stock.getFree().compareTo(qty) < 0) {
                throw new BizException("投料库存可用量不足：" + stock.getGoodsName());
            }
            locationLockService.assertLocationWritable(stock.getLocationId(), "库内加工投料");
            BigDecimal before = nullSafe(stock.getTotal());
            BigDecimal beforeFree = nullSafe(stock.getFree());
            if (stockMapper.consumeFree(stock.getId(), stock.getLocationId(), qty) == 0) {
                throw new BizException("库存已变化或可用量不足，请刷新后重试：" + stock.getGoodsName());
            }
            StockEntity after = stockService.getById(stock.getId());
            BigDecimal afterTotal = after == null ? before.subtract(qty) : nullSafe(after.getTotal());
            BigDecimal afterFree = after == null ? beforeFree.subtract(qty) : nullSafe(after.getFree());
            saveRecord(process, "PROCESS_SOURCE", stock, qty.negate(), before, beforeFree, afterTotal, afterFree,
                    "库内加工投料");
        }

        for (ProcessTargetEntity target : targets) {
            LocationEntity location = locationService.getById(target.getLocationId());
            if (location == null) {
                throw new BizException("产出库位不存在：" + target.getLocationCode());
            }
            locationLockService.assertLocationWritable(location.getId(), "库内加工产出");
            GoodsEntity goods = goodsService.getById(target.getGoodsId());
            if (goods == null) {
                throw new BizException("产出货品不存在：" + target.getGoodsCode());
            }
            BigDecimal qty = target.getPlanNum();
            StockEntity stock = new StockEntity();
            stock.setId(IdWorker.getId());
            stock.setTenantId(TenantContext.require());
            stock.setWarehouseId(process.getWarehouseId());
            stock.setWarehouseName(process.getWarehouseName());
            AreaEntity area = location.getAreaId() == null ? null : areaService.getById(location.getAreaId());
            stock.setAreaId(location.getAreaId());
            stock.setAreaName(area == null ? null : area.getName());
            stock.setLocationId(location.getId());
            stock.setLocationCode(location.getCode());
            stock.setLocationName(location.getName());
            stock.setOwnerId(process.getOwnerId());
            stock.setOwnerCode(processOwnerCode(process));
            stock.setOwnerName(process.getOwnerName());
            stock.setGoodsId(goods.getId());
            stock.setGoodsCode(goods.getCode());
            stock.setGoodsName(goods.getName());
            stock.setGoodsTypeId(goods.getTypeId());
            stock.setBatchNo(target.getBatchNo() == null ? "" : target.getBatchNo());
            stock.setProduceDate(target.getProduceDate());
            stock.setExpireDate(target.getExpireDate());
            stock.setTotal(qty);
            stock.setFrozen(BigDecimal.ZERO);
            stock.setManualFrozen(BigDecimal.ZERO);
            stock.setFree(qty);
            stock.setStatus(1);
            stock.setRemark("库内加工产出：" + process.getCode());
            stockMapper.upsertInboundStock(stock, qty, BigDecimal.ZERO, qty);
            StockEntity after = stockService.lambdaQuery()
                    .eq(StockEntity::getWarehouseId, process.getWarehouseId())
                    .eq(StockEntity::getOwnerId, process.getOwnerId())
                    .eq(StockEntity::getGoodsId, goods.getId())
                    .eq(StockEntity::getBatchNo, stock.getBatchNo())
                    .eq(StockEntity::getLocationId, location.getId())
                    .eq(StockEntity::getStatus, 1)
                    .one();
            BigDecimal afterTotal = after == null ? qty : nullSafe(after.getTotal());
            BigDecimal afterFree = after == null ? qty : nullSafe(after.getFree());
            saveRecord(process, "PROCESS_TARGET", stock, qty, afterTotal.subtract(qty), afterFree.subtract(qty),
                    afterTotal, afterFree, "库内加工产出");
        }

        process.setStatus(2);
        process.setCompleteTime(LocalDateTime.now());
        processService.updateById(process);
        return success(process);
    }

    @Operation(summary = "取消库内加工单")
    @PutMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        ProcessEntity process = requireFound(processService.getById(id));
        if (process.getStatus() != null && process.getStatus() == 3) {
            return success();
        }
        if (process.getStatus() != null && process.getStatus() == 2) {
            throw new BizException("加工单已完成，不能取消");
        }
        String remark = body == null || body.get("reason") == null
                ? "手工取消" : String.valueOf(body.get("reason"));
        process.setStatus(3);
        process.setRemark(process.getRemark() == null ? remark : process.getRemark() + "；取消原因：" + remark);
        processService.updateById(process);
        return success();
    }

    private void validateShape(Integer type, List<ProcessSaveDTO.Source> sources, List<ProcessSaveDTO.Target> targets) {
        if (sources.isEmpty()) {
            throw new BizException("至少需要一条投料明细");
        }
        if (targets.isEmpty()) {
            throw new BizException("至少需要一条产出明细");
        }
        if (type == 2) {
            if (sources.size() != 1) {
                throw new BizException("拆分只能有一条投料");
            }
            if (targets.size() < 2) {
                throw new BizException("拆分至少要有两条产出");
            }
            return;
        }
        if (targets.size() != 1) {
            throw new BizException("加工或合并只能有一条产出");
        }
    }

    private void assertScope(Long warehouseId, Long ownerId, StockEntity stock) {
        if (!Objects.equals(stock.getWarehouseId(), warehouseId)) {
            throw new BizException("投料库存与加工单仓库不一致：" + stock.getGoodsName());
        }
        if (!Objects.equals(stock.getOwnerId(), ownerId)) {
            throw new BizException("投料库存与加工单货主不一致：" + stock.getGoodsName());
        }
    }

    private void saveRecord(ProcessEntity process, String way, StockEntity stock, BigDecimal alteration,
                            BigDecimal before, BigDecimal beforeFree, BigDecimal after, BigDecimal afterFree,
                            String remark) {
        StockRecordEntity record = new StockRecordEntity();
        record.setType("PROCESS");
        record.setWay(way);
        record.setSourceId(process.getId());
        record.setCode(process.getCode());
        record.setLocationId(stock.getLocationId());
        record.setLocationName(stock.getLocationName());
        record.setGoodsId(stock.getGoodsId());
        record.setGoodsName(stock.getGoodsName());
        record.setBatchNo(stock.getBatchNo());
        record.setOriginal(before);
        record.setOriginalFree(beforeFree);
        record.setAlteration(alteration);
        record.setResult(after);
        record.setResultFree(afterFree);
        record.setStatus(1);
        record.setRemark(remark);
        stockRecordService.save(record);
    }

    private List<ProcessSourceEntity> sourcesOf(Long processId) {
        return sourceService.lambdaQuery()
                .eq(ProcessSourceEntity::getMasterId, processId)
                .orderByAsc(ProcessSourceEntity::getId)
                .list();
    }

    private List<ProcessTargetEntity> targetsOf(Long processId) {
        return targetService.lambdaQuery()
                .eq(ProcessTargetEntity::getMasterId, processId)
                .orderByAsc(ProcessTargetEntity::getId)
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

    private ProcessEntity requireFound(ProcessEntity process) {
        if (process == null) {
            throw new BizException("加工单不存在");
        }
        return process;
    }

    private Long processWarehouseId(ProcessSaveDTO data) {
        return data.getWarehouseId();
    }

    private Long processOwnerId(ProcessSaveDTO data) {
        return data.getOwnerId();
    }

    private String processOwnerCode(ProcessEntity process) {
        OwnerEntity owner = ownerService.getById(process.getOwnerId());
        return owner == null ? null : owner.getCode();
    }
}
