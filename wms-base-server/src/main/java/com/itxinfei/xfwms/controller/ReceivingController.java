package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.ReceiptListMapper;
import com.itxinfei.xfwms.dao.ReceiptMapper;
import com.itxinfei.xfwms.dao.ReceivingMapper;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.entity.GroundingEntity;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import com.itxinfei.xfwms.entity.ReceivingEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.entity.OwnerEntity;
import com.itxinfei.xfwms.service.BatchService;
import com.itxinfei.xfwms.service.GroundingService;
import com.itxinfei.xfwms.service.InboundTaskMirrorService;
import com.itxinfei.xfwms.service.OwnerService;
import com.itxinfei.xfwms.service.ReceiptListService;
import com.itxinfei.xfwms.service.ReceiptService;
import com.itxinfei.xfwms.service.ReceivingService;
import com.itxinfei.xfwms.service.StockRecordService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 收货任务
 */
@Slf4j
@RestController
@RequestMapping("/receiving")
@Tag(name = "收货任务")
public class ReceivingController extends BaseController {

    private final ReceivingService receivingService;
    private final ReceivingMapper receivingMapper;
    private final ReceiptService receiptService;
    private final ReceiptMapper receiptMapper;
    private final ReceiptListService receiptListService;
    private final ReceiptListMapper receiptListMapper;
    private final GroundingService groundingService;
    private final BatchService batchService;
    private final InboundTaskMirrorService mirrorService;
    private final StockService stockService;
    private final StockMapper stockMapper;
    private final StockRecordService stockRecordService;
    private final WarehouseService warehouseService;
    private final OwnerService ownerService;

    public ReceivingController(ReceivingService receivingService,
                              ReceivingMapper receivingMapper,
                              ReceiptService receiptService,
                              ReceiptMapper receiptMapper,
                              ReceiptListService receiptListService,
                              ReceiptListMapper receiptListMapper,
                              GroundingService groundingService,
                              BatchService batchService,
                              InboundTaskMirrorService mirrorService,
                              StockService stockService,
                              StockMapper stockMapper,
                              StockRecordService stockRecordService,
                              WarehouseService warehouseService,
                              OwnerService ownerService) {
        this.receivingService = receivingService;
        this.receivingMapper = receivingMapper;
        this.receiptService = receiptService;
        this.receiptMapper = receiptMapper;
        this.receiptListService = receiptListService;
        this.receiptListMapper = receiptListMapper;
        this.groundingService = groundingService;
        this.batchService = batchService;
        this.mirrorService = mirrorService;
        this.stockService = stockService;
        this.stockMapper = stockMapper;
        this.stockRecordService = stockRecordService;
        this.warehouseService = warehouseService;
        this.ownerService = ownerService;
    }

    @Operation(summary = "分页查询收货任务")
    @GetMapping("/page")
    public R<IPage<ReceivingEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ReceivingEntity> page = getPage();
        IPage<ReceivingEntity> result = receivingService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询收货任务（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<ReceivingEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<ReceivingEntity> page = getPage();
        IPage<ReceivingEntity> result = receivingService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询收货任务")
    @GetMapping("/list")
    public R<List<ReceivingEntity>> list(@RequestParam Map<String, Object> data) {
        return success(receivingService.list(data));
    }

    @Operation(summary = "新增收货任务")
    @PostMapping
    public R<ReceivingEntity> save(@RequestBody ReceivingEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(0);
        }
        receivingService.save(data);
        return success(data);
    }

    @Operation(summary = "修改收货任务")
    @PutMapping
    public R<Void> update(@RequestBody ReceivingEntity data) {
        receivingService.updateById(data);
        return success();
    }

    @Operation(summary = "删除收货任务")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        receivingService.removeById(id);
        return success();
    }

    @Operation(summary = "收货任务详情")
    @GetMapping("/{id}")
    public R<ReceivingEntity> get(@PathVariable Long id) {
        return success(requireFound(receivingService.getById(id)));
    }

    @Operation(summary = "分派收货任务")
    @PostMapping("/distribute")
    public R<Void> distribute(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        ReceivingEntity task = receivingService.getById(id);
        if (task == null) {
            throw new BizException("收货任务不存在");
        }
        if (task.getStatus() != 0 && task.getStatus() != 1) {
            throw new BizException("任务已完成或已取消，不能分派");
        }
        ReceivingEntity update = new ReceivingEntity();
        update.setId(id);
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
        if (data.get("areaId") != null) {
            update.setAreaId(Long.valueOf(String.valueOf(data.get("areaId"))));
        }
        receivingService.updateById(update);
        return success();
    }

    @Operation(summary = "录入收货数量")
    @PostMapping("/receive")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> receive(@RequestBody Map<String, Object> data) {
        Long receivingId = Long.valueOf(String.valueOf(data.get("receivingId") == null ? data.get("id") : data.get("receivingId")));
        Long listId = Long.valueOf(String.valueOf(data.get("listId")));
        int num = Integer.parseInt(String.valueOf(data.get("num")));
        if (num <= 0) {
            throw new BizException("收货数量必须大于 0");
        }
        int damaged = data.get("damagedNum") == null ? 0 : Integer.parseInt(String.valueOf(data.get("damagedNum")));
        if (damaged < 0) {
            throw new BizException("破损数量不能小于 0");
        }
        ReceivingEntity task = receivingService.getById(receivingId);
        if (task == null) {
            throw new BizException("收货任务不存在");
        }
        if (task.getStatus() == 3 || task.getStatus() == 2) {
            throw new BizException("任务已完成或已取消，不能继续收货");
        }
        ReceiptListEntity detail = receiptListService.getById(listId);
        if (detail == null || !detail.getMasterId().equals(task.getReceiptId())) {
            throw new BizException("明细行不属于该收货任务");
        }
        if (detail.getReceivingId() != null && !detail.getReceivingId().equals(receivingId)) {
            throw new BizException("明细行已拆分到其他收货任务");
        }
        int received = detail.getReceivedNum() == null ? 0 : detail.getReceivedNum();
        int plan = detail.getPlanNum() == null ? 0 : detail.getPlanNum();
        if (received + num + damaged > plan) {
            throw new BizException("收货数量与破损数量之和超过计划数量，不允许超收");
        }
        String batchNo = data.get("batchNo") == null ? null : String.valueOf(data.get("batchNo"));
        java.time.LocalDate produceDate = null;
        if (data.get("produceDate") != null && !String.valueOf(data.get("produceDate")).isBlank()) {
            try {
                produceDate = java.time.LocalDate.parse(String.valueOf(data.get("produceDate")));
            } catch (Exception e) {
                throw new BizException("生产日期格式应为 yyyy-MM-dd");
            }
        }
        int detailUpdated = receiptListMapper.addReceived(listId, receivingId, num, damaged, batchNo, produceDate);
        if (detailUpdated == 0) {
            throw new BizException(5001, "收货数量已变化或超过计划数量，请刷新后重试");
        }
        if (receivingMapper.addReceivedNum(receivingId, num) == 0) {
            throw new BizException(5001, "收货任务状态已变化，请刷新后重试");
        }

        ReceiptEntity receipt = receiptService.getById(task.getReceiptId());
        if (receipt != null && receiptMapper.addReceivedNum(receipt.getId(), num) == 0) {
            throw new BizException(5001, "入库单状态已变化，请刷新后重试");
        }
        return success();
    }

    @Operation(summary = "完成收货（生成上架任务）")
    @PostMapping("/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> complete(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id") == null ? data.get("receivingId") : data.get("id")));
        ReceivingEntity task = receivingService.getById(id);
        if (task == null) {
            throw new BizException("收货任务不存在");
        }
        if (task.getStatus() == 3) {
            throw new BizException("任务已取消");
        }
        if (task.getStatus() == 2) {
            return success();
        }
        ReceiptEntity receipt = receiptMapper.selectByIdForUpdate(task.getReceiptId());
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        task = receivingMapper.selectByIdForUpdate(id);
        if (task == null) {
            throw new BizException("收货任务不存在");
        }
        if (task.getStatus() == 3) {
            throw new BizException("任务已取消");
        }
        if (task.getStatus() == 2) {
            return success();
        }
        LocalDateTime finishTime = LocalDateTime.now();
        if (receivingMapper.completeIfRunning(id, finishTime) == 0) {
            ReceivingEntity latest = receivingService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("任务已取消，不能完成收货");
            }
            throw new BizException(5001, "收货任务状态已变化，请刷新后重试");
        }
        List<ReceiptListEntity> taskDetails = receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getReceivingId, id)
                .list();
        List<ReceiptListEntity> details = taskDetails.isEmpty()
                ? receiptListService.lambdaQuery().eq(ReceiptListEntity::getMasterId, receipt.getId()).list()
                : taskDetails;
        int seq = 0;
        for (ReceiptListEntity detail : details) {
            int receivedNum = detail.getReceivedNum() == null ? 0 : detail.getReceivedNum();
            if (receivedNum <= 0) {
                continue;
            }
            batchService.ensure(detail.getGoodsId(), detail.getGoodsCode(), detail.getGoodsName(),
                    detail.getBatchNo(), detail.getProduceDate(), detail.getExpireDate());
            mirrorService.receivingList(task, receipt, detail);
            GroundingEntity grounding = new GroundingEntity();
            grounding.setCode(task.getCode() + "-G" + (++seq));
            grounding.setReceiptId(receipt.getId());
            grounding.setReceivingId(id);
            grounding.setListId(detail.getId());
            grounding.setGoodsId(detail.getGoodsId());
            grounding.setGoodsCode(detail.getGoodsCode());
            grounding.setGoodsName(detail.getGoodsName());
            grounding.setBatchNo(detail.getBatchNo());
            grounding.setPlanNum(receivedNum);
            grounding.setPutNum(0);
            grounding.setStatus(0);
            groundingService.save(grounding);
            // 每个收货任务完成即落“待上架库存”，避免同单其他任务先上架后重复补记。
            addPendingStock(receipt, detail, receivedNum);
        }
        if (seq == 0) {
            throw new BizException("没有实收数量，不能完成收货");
        }

        receiptMapper.markReceivedIfAllDone(receipt.getId());
        mirrorService.log(receipt.getId(), id, "RECEIVING", "COMPLETE", 2,
                task.getOperatorId(), task.getOperatorName(), "收货完成，生成上架任务 " + seq + " 条");
        return success();
    }

    private void addPendingStock(ReceiptEntity receipt, ReceiptListEntity detail, int num) {
        String batchNo = detail.getBatchNo() == null ? "" : detail.getBatchNo();
        BigDecimal qty = BigDecimal.valueOf(num);
        WarehouseEntity warehouse = warehouseService.getById(receipt.getWarehouseId());
        OwnerEntity owner = ownerService.getById(receipt.getOwnerId());
        StockEntity stock = new StockEntity();
        stock.setId(IdWorker.getId());
        stock.setTenantId(TenantContext.require());
        stock.setWarehouseId(receipt.getWarehouseId());
        stock.setWarehouseName(warehouse == null ? null : warehouse.getName());
        stock.setAreaId(detail.getAreaId());
        stock.setLocationId(0L);
        stock.setLocationCode("PENDING");
        stock.setLocationName("待上架");
        stock.setOwnerId(receipt.getOwnerId());
        stock.setOwnerCode(owner == null ? null : owner.getCode());
        stock.setOwnerName(owner == null ? null : owner.getName());
        stock.setGoodsId(detail.getGoodsId());
        stock.setGoodsCode(detail.getGoodsCode());
        stock.setGoodsName(detail.getGoodsName());
        stock.setBatchNo(batchNo);
        stock.setProduceDate(detail.getProduceDate());
        stock.setExpireDate(detail.getExpireDate());
        stock.setTotal(qty);
        stock.setFrozen(qty);
        stock.setFree(BigDecimal.ZERO);
        stock.setStatus(0);
        stock.setRemark("收货待上架");
        stockMapper.upsertInboundStock(stock, qty, qty, BigDecimal.ZERO);

        StockEntity after = stockService.lambdaQuery()
                .eq(StockEntity::getWarehouseId, receipt.getWarehouseId())
                .eq(StockEntity::getOwnerId, receipt.getOwnerId())
                .eq(StockEntity::getGoodsId, detail.getGoodsId())
                .eq(StockEntity::getBatchNo, batchNo)
                .eq(StockEntity::getStatus, 0)
                .eq(StockEntity::getLocationId, 0L)
                .one();
        BigDecimal afterTotal = after == null || after.getTotal() == null ? qty : after.getTotal();
        BigDecimal before = afterTotal.subtract(qty);

        StockRecordEntity record = new StockRecordEntity();
        record.setType("INBOUND");
        record.setWay("RECEIVING_PENDING");
        record.setSourceId(receipt.getId());
        record.setCode(receipt.getCode());
        record.setGoodsId(detail.getGoodsId());
        record.setGoodsName(detail.getGoodsName());
        record.setBatchNo(batchNo);
        record.setOriginal(before);
        record.setOriginalFree(BigDecimal.ZERO);
        record.setAlteration(qty);
        record.setResult(afterTotal);
        record.setResultFree(BigDecimal.ZERO);
        record.setStatus(1);
        record.setRemark("收货完成，待上架");
        stockRecordService.save(record);
    }
}
