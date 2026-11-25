package com.itxinfei.wms.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.*;
import com.itxinfei.wms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * PDA 聚合接口：任务列表、任务详情、统一提交。
 * 统一提交复用 PC 端已有业务接口，保证 PC/PDA 数据一致。
 */
@Slf4j
@RestController
@RequestMapping("/pda")
@Tag(name = "PDA 作业")
public class PdaController extends BaseController {

    private final ReceivingService receivingService;
    private final GroundingService groundingService;
    private final PickingService pickingService;
    private final HandoverService handoverService;
    private final CheckTaskService checkTaskService;
    private final CheckListService checkListService;
    private final ReceiptListService receiptListService;
    private final OutboundListService outboundListService;
    private final ReceivingController receivingController;
    private final GroundingController groundingController;
    private final PickingController pickingController;
    private final HandoverController handoverController;
    private final CheckTaskController checkTaskController;
    private final com.itxinfei.wms.dao.PdaSubmitLogMapper pdaSubmitLogMapper;
    private final GoodsService goodsService;
    private final StockService stockService;
    private final ReceiptService receiptService;

    public PdaController(ReceivingService receivingService,
                         GroundingService groundingService,
                         PickingService pickingService,
                         HandoverService handoverService,
                         CheckTaskService checkTaskService,
                         CheckListService checkListService,
                         ReceiptListService receiptListService,
                         OutboundListService outboundListService,
                         ReceivingController receivingController,
                         GroundingController groundingController,
                         PickingController pickingController,
                         HandoverController handoverController,
                         CheckTaskController checkTaskController,
                         com.itxinfei.wms.dao.PdaSubmitLogMapper pdaSubmitLogMapper,
                         GoodsService goodsService,
                         StockService stockService,
                         ReceiptService receiptService) {
        this.receivingService = receivingService;
        this.groundingService = groundingService;
        this.pickingService = pickingService;
        this.handoverService = handoverService;
        this.checkTaskService = checkTaskService;
        this.checkListService = checkListService;
        this.receiptListService = receiptListService;
        this.outboundListService = outboundListService;
        this.receivingController = receivingController;
        this.groundingController = groundingController;
        this.pickingController = pickingController;
        this.handoverController = handoverController;
        this.checkTaskController = checkTaskController;
        this.pdaSubmitLogMapper = pdaSubmitLogMapper;
        this.goodsService = goodsService;
        this.stockService = stockService;
        this.receiptService = receiptService;
    }

    @Operation(summary = "PDA 待办任务聚合列表")
    @GetMapping("/task/list")
    public R<List<Map<String, Object>>> taskList(@RequestParam(required = false) Long warehouseId,
                                                 @RequestParam(required = false) String type,
                                                 @RequestParam(required = false) Integer status) {
        List<Map<String, Object>> tasks = new ArrayList<>();
        boolean all = type == null || type.isBlank();
        if (all || "receiving".equals(type)) {
            receivingService.lambdaQuery()
                    .eq(warehouseId != null, ReceivingEntity::getWarehouseId, warehouseId)
                    .lt(ReceivingEntity::getStatus, 2)
                    .eq(status != null, ReceivingEntity::getStatus, status)
                    .orderByAsc(ReceivingEntity::getCreateTime)
                    .list()
                    .forEach(item -> tasks.add(task("receiving", item.getId(), item.getCode(), item.getStatus(),
                            item.getPlanNum(), item.getReceivedNum(), item.getOperatorName(), item.getStartTime(),
                            item.getWarehouseId(), item.getCreateTime())));
        }
        if (all || "grounding".equals(type)) {
            groundingService.lambdaQuery()
                    .lt(GroundingEntity::getStatus, 2)
                    .eq(status != null, GroundingEntity::getStatus, status)
                    .orderByAsc(GroundingEntity::getCreateTime)
                    .list()
                    .forEach(item -> tasks.add(task("grounding", item.getId(), item.getCode(), item.getStatus(),
                            item.getPlanNum(), item.getPutNum(), item.getOperatorName(), item.getStartTime(),
                            null, item.getCreateTime())));
        }
        if (all || "picking".equals(type)) {
            pickingService.lambdaQuery()
                    .eq(warehouseId != null, PickingEntity::getWarehouseId, warehouseId)
                    .lt(PickingEntity::getStatus, 2)
                    .eq(status != null, PickingEntity::getStatus, status)
                    .orderByAsc(PickingEntity::getCreateTime)
                    .list()
                    .forEach(item -> tasks.add(task("picking", item.getId(), item.getCode(), item.getStatus(),
                            item.getPickingNum(), item.getRealNum(), item.getPersonName(), null,
                            item.getWarehouseId(), item.getCreateTime())));
        }
        if (all || "handover".equals(type)) {
            handoverService.lambdaQuery()
                    .lt(HandoverEntity::getStatus, 2)
                    .eq(status != null, HandoverEntity::getStatus, status)
                    .orderByAsc(HandoverEntity::getCreateTime)
                    .list()
                    .forEach(item -> tasks.add(task("handover", item.getId(), item.getCode(), item.getStatus(),
                            null, null, item.getHandoverName(), null,
                            null, item.getCreateTime())));
        }
        if (all || "check".equals(type)) {
            checkTaskService.lambdaQuery()
                    .eq(warehouseId != null, CheckTaskEntity::getWarehouseId, warehouseId)
                    .lt(CheckTaskEntity::getStatus, 2)
                    .eq(status != null, CheckTaskEntity::getStatus, status)
                    .orderByAsc(CheckTaskEntity::getCreateTime)
                    .list()
                    .forEach(item -> tasks.add(task("check", item.getId(), item.getCode(), item.getStatus(),
                            item.getStockTotal(), item.getCheckTotal(), item.getPersonName(), null,
                            item.getWarehouseId(), item.getCreateTime())));
        }
        tasks.sort(Comparator.comparingInt(t -> ((Number) t.get("status")).intValue()));
        return success(tasks);
    }

    @Operation(summary = "PDA 单任务详情")
    @GetMapping("/task/{type}/{id}")
    public R<Map<String, Object>> taskDetail(@PathVariable String type, @PathVariable Long id) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("type", type);
        switch (type) {
            case "receiving" -> {
                ReceivingEntity task = require(receivingService.getById(id), "收货任务不存在");
                detail.put("task", task);
                List<ReceiptListEntity> rows = receiptListService.lambdaQuery()
                        .eq(ReceiptListEntity::getMasterId, task.getReceiptId()).list();
                rows.forEach(row -> row.setBarCode(barCodeOf(row.getGoodsId())));
                detail.put("rows", rows);
            }
            case "grounding" -> {
                GroundingEntity task = require(groundingService.getById(id), "上架任务不存在");
                task.setBarCode(barCodeOf(task.getGoodsId()));
                ReceiptEntity receipt = receiptService.getById(task.getReceiptId());
                StockEntity suggestion = stockService.lambdaQuery()
                        .eq(receipt != null, StockEntity::getWarehouseId, receipt == null ? null : receipt.getWarehouseId())
                        .eq(receipt != null, StockEntity::getOwnerId, receipt == null ? null : receipt.getOwnerId())
                        .eq(StockEntity::getGoodsId, task.getGoodsId())
                        .eq(StockEntity::getStatus, 1)
                        .gt(StockEntity::getFree, BigDecimal.ZERO)
                        .orderByDesc(StockEntity::getFree)
                        .last("LIMIT 1")
                        .one();
                if (suggestion != null) {
                    task.setSuggestLocationId(suggestion.getLocationId());
                    task.setSuggestLocationCode(suggestion.getLocationCode());
                    task.setSuggestLocationName(suggestion.getLocationName());
                }
                detail.put("task", task);
                detail.put("rows", List.of(task));
            }
            case "picking" -> {
                PickingEntity task = require(pickingService.getById(id), "拣货任务不存在");
                detail.put("task", task);
                List<OutboundListEntity> rows = outboundListService.lambdaQuery()
                        .eq(OutboundListEntity::getMasterId, task.getMasterId()).list();
                fillStockLocation(rows);
                detail.put("rows", rows);
            }
            case "handover" -> {
                HandoverEntity task = require(handoverService.getById(id), "交接任务不存在");
                detail.put("task", task);
                List<OutboundListEntity> rows = outboundListService.lambdaQuery()
                        .eq(OutboundListEntity::getMasterId, task.getMasterId()).list();
                fillStockLocation(rows);
                int expected = rows.stream().mapToInt(row -> {
                    BigDecimal planned = row.getOutboundNum() == null ? BigDecimal.ZERO : row.getOutboundNum();
                    BigDecimal diff = row.getDifferenceNum() == null ? BigDecimal.ZERO : row.getDifferenceNum();
                    return Math.max(0, planned.subtract(diff).intValue());
                }).sum();
                detail.put("expectedNum", expected);
                detail.put("rows", rows);
            }
            case "check" -> {
                CheckTaskEntity task = require(checkTaskService.getById(id), "盘点任务不存在");
                detail.put("task", task);
                List<CheckListEntity> rows = checkListService.lambdaQuery()
                        .eq(CheckListEntity::getTaskId, id).list();
                rows.forEach(row -> row.setGoodsBarCode(barCodeOf(row.getGoodsCode())));
                detail.put("rows", rows);
            }
            default -> throw new BizException("不支持的任务类型: " + type);
        }
        return success(detail);
    }

    @Operation(summary = "PDA 统一提交（clientSeq 幂等）")
    @PostMapping("/submit")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> submit(@RequestBody Map<String, Object> data) {
        String clientSeq = stringValue(data.get("clientSeq"));
        String type = stringValue(data.get("type"));
        Long taskId = data.get("taskId") == null ? null : Long.valueOf(stringValue(data.get("taskId")));
        if (clientSeq == null || clientSeq.isBlank()) {
            throw new BizException("clientSeq 不能为空");
        }
        if (type == null || taskId == null) {
            throw new BizException("type/taskId 不能为空");
        }
        PdaSubmitLogEntity existed = pdaSubmitLogMapper.selectOne(
                Wrappers.<PdaSubmitLogEntity>lambdaQuery()
                        .eq(PdaSubmitLogEntity::getClientSeq, clientSeq));
        if (existed != null) {
            return success(readResult(existed.getResultJson()));
        }
        List<Map<String, Object>> rows = castRows(data.get("rows"));
        Map<String, Object> extra = castMap(data.get("extra"));
        execute(type, taskId, rows, extra);

        Map<String, Object> result = taskState(type, taskId);
        result.put("clientSeq", clientSeq);
        result.put("accepted", true);
        PdaSubmitLogEntity log = new PdaSubmitLogEntity();
        log.setClientSeq(clientSeq);
        log.setTaskType(type);
        log.setTaskId(taskId);
        log.setResultJson(writeJson(result));
        pdaSubmitLogMapper.insert(log);
        return success(result);
    }

    private void execute(String type, Long taskId, List<Map<String, Object>> rows, Map<String, Object> extra) {
        switch (type) {
            case "receiving" -> {
                for (Map<String, Object> row : rows) {
                    Map<String, Object> receive = new HashMap<>(row);
                    receive.put("receivingId", taskId);
                    if (!receive.containsKey("listId") && receive.containsKey("id")) {
                        receive.put("listId", receive.get("id"));
                    }
                    receivingController.receive(receive);
                }
                if (Boolean.TRUE.equals(extra.get("complete"))) {
                    receivingController.complete(Map.of("id", taskId));
                }
            }
            case "grounding" -> {
                Object locationId = extra.get("locationId");
                if (locationId == null) {
                    throw new BizException("上架必须指定库位");
                }
                Map<String, Object> distribute = new HashMap<>(extra);
                distribute.put("id", taskId);
                groundingController.distribute(distribute);
                Map<String, Object> complete = new HashMap<>();
                complete.put("id", taskId);
                if (extra.get("num") != null) {
                    complete.put("num", extra.get("num"));
                }
                groundingController.complete(complete);
            }
            case "picking" -> {
                Map<String, Object> complete = new HashMap<>();
                complete.put("id", taskId);
                if (extra.get("realNum") != null) {
                    complete.put("realNum", extra.get("realNum"));
                }
                if (extra.get("rows") instanceof List<?> list) {
                    complete.put("rows", list);
                }
                pickingController.complete(complete);
            }
            case "handover" -> {
                Map<String, Object> complete = new HashMap<>(extra);
                complete.put("id", taskId);
                handoverController.complete(complete);
            }
            case "check" -> {
                for (Map<String, Object> row : rows) {
                    Object listId = row.get("listId") == null ? row.get("id") : row.get("listId");
                    if (listId == null || row.get("checkNum") == null) {
                        throw new BizException("盘点行必须包含 listId/checkNum");
                    }
                    CheckListEntity list = checkListService.getById(Long.valueOf(stringValue(listId)));
                    if (list == null || !taskId.equals(list.getTaskId())) {
                        throw new BizException("盘点行不属于当前任务");
                    }
                    BigDecimal checkNum = new BigDecimal(stringValue(row.get("checkNum")));
                    CheckListEntity update = new CheckListEntity();
                    update.setId(list.getId());
                    update.setCheckNum(checkNum);
                    update.setDifferenceNum(checkNum.subtract(list.getStockNum() == null ? BigDecimal.ZERO : list.getStockNum()));
                    if (row.get("diffReason") != null) {
                        update.setDiffReason(String.valueOf(row.get("diffReason")));
                    }
                    checkListService.updateById(update);
                }
                if (Boolean.TRUE.equals(extra.get("complete"))) {
                    R<Map<String, Object>> completed = checkTaskController.complete(List.of(taskId));
                    Object errors = completed.getData() == null ? null : completed.getData().get("errors");
                    if (errors instanceof List<?> list && !list.isEmpty()) {
                        throw new BizException(String.valueOf(list.get(0)));
                    }
                }
            }
            default -> throw new BizException("不支持的任务类型: " + type);
        }
    }

    private Map<String, Object> taskState(String type, Long taskId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", type);
        result.put("taskId", taskId);
        switch (type) {
            case "receiving" -> {
                ReceivingEntity task = receivingService.getById(taskId);
                result.put("code", task == null ? null : task.getCode());
                result.put("status", task == null ? null : task.getStatus());
                result.put("receivedNum", task == null ? null : task.getReceivedNum());
            }
            case "grounding" -> {
                GroundingEntity task = groundingService.getById(taskId);
                result.put("code", task == null ? null : task.getCode());
                result.put("status", task == null ? null : task.getStatus());
                result.put("putNum", task == null ? null : task.getPutNum());
                result.put("locationId", task == null ? null : task.getLocationId());
            }
            case "picking" -> {
                PickingEntity task = pickingService.getById(taskId);
                result.put("code", task == null ? null : task.getCode());
                result.put("status", task == null ? null : task.getStatus());
                result.put("realNum", task == null ? null : task.getRealNum());
            }
            case "handover" -> {
                HandoverEntity task = handoverService.getById(taskId);
                result.put("code", task == null ? null : task.getCode());
                result.put("status", task == null ? null : task.getStatus());
            }
            case "check" -> {
                CheckTaskEntity task = checkTaskService.getById(taskId);
                result.put("code", task == null ? null : task.getCode());
                result.put("status", task == null ? null : task.getStatus());
                result.put("checkTotal", task == null ? null : task.getCheckTotal());
            }
            default -> {
            }
        }
        return result;
    }

    private Map<String, Object> task(String type, Long id, String code, Integer status,
                                     Number plan, Number actual, String operator, LocalDateTime startTime,
                                     Long warehouseId, LocalDateTime createTime) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        map.put("taskId", id);
        map.put("code", code);
        map.put("status", status == null ? 0 : status);
        map.put("planNum", plan);
        map.put("actualNum", actual);
        map.put("operator", operator);
        map.put("startTime", startTime);
        map.put("warehouseId", warehouseId);
        map.put("createTime", createTime);
        map.put("waitMinutes", createTime == null ? 0
                : (int) Math.max(0, java.time.Duration.between(createTime, LocalDateTime.now()).toMinutes()));
        return map;
    }

    private String barCodeOf(Long goodsId) {
        if (goodsId == null) {
            return null;
        }
        GoodsEntity goods = goodsService.getById(goodsId);
        return goods == null ? null : goods.getBarcode();
    }

    private String barCodeOf(String goodsCode) {
        if (goodsCode == null || goodsCode.isBlank()) {
            return null;
        }
        GoodsEntity goods = goodsService.lambdaQuery().eq(GoodsEntity::getCode, goodsCode).last("LIMIT 1").one();
        return goods == null ? null : goods.getBarcode();
    }

    private void fillStockLocation(List<OutboundListEntity> rows) {
        for (OutboundListEntity row : rows) {
            row.setBarCode(barCodeOf(row.getGoodsId()));
            if (row.getStockId() == null) {
                continue;
            }
            StockEntity stock = stockService.getById(row.getStockId());
            if (stock != null) {
                row.setLocationCode(stock.getLocationCode());
                row.setLocationName(stock.getLocationName());
                row.setBatchNo(stock.getBatchNo());
            }
        }
    }

    private <T> T require(T value, String message) {
        if (value == null) {
            throw new BizException(message);
        }
        return value;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        if (value instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return new LinkedHashMap<>();
    }

    private Map<String, Object> readResult(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            JSONObject object = JSONUtil.parseObj(json);
            return new LinkedHashMap<>(object);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return JSONUtil.toJsonStr(value);
        } catch (Exception e) {
            return "{}";
        }
    }
}
