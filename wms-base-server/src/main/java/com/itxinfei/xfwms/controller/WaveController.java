package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.entity.OutboundEntity;
import com.itxinfei.xfwms.entity.OutboundListEntity;
import com.itxinfei.xfwms.entity.PickingEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.WaveEntity;
import com.itxinfei.xfwms.factory.CodeFactory;
import com.itxinfei.xfwms.service.OutboundListService;
import com.itxinfei.xfwms.service.OutboundService;
import com.itxinfei.xfwms.service.PickingService;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.WaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 波次：把多张同仓同货主新建出库单一起释放，并按库位 + 货品汇总出合并拣货清单。
 * 底层仍保留一单一拣货任务，波次只负责批次关系和操作视图，库存分配、缺货、交接沿用原链路。
 */
@RestController
@RequestMapping("/wave")
@Tag(name = "波次")
public class WaveController extends BaseController {

    private final WaveService waveService;
    private final OutboundService outboundService;
    private final OutboundListService outboundListService;
    private final PickingService pickingService;
    private final StockService stockService;
    private final CodeFactory codeFactory;
    private final OutboundController outboundController;
    private final PickingController pickingController;

    public WaveController(WaveService waveService, OutboundService outboundService,
                          OutboundListService outboundListService, PickingService pickingService,
                          StockService stockService, CodeFactory codeFactory,
                          OutboundController outboundController, PickingController pickingController) {
        this.waveService = waveService;
        this.outboundService = outboundService;
        this.outboundListService = outboundListService;
        this.pickingService = pickingService;
        this.stockService = stockService;
        this.codeFactory = codeFactory;
        this.outboundController = outboundController;
        this.pickingController = pickingController;
    }

    @Operation(summary = "分页查询波次")
    @GetMapping("/page")
    public R<IPage<WaveEntity>> page(@RequestParam Map<String, Object> data) {
        Page<WaveEntity> page = getPage();
        IPage<WaveEntity> result = waveService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        for (WaveEntity wave : page.getRecords()) {
            refreshStatus(wave);
        }
        return success(page);
    }

    @Operation(summary = "不分页查询波次")
    @GetMapping("/list")
    public R<List<WaveEntity>> list(@RequestParam Map<String, Object> data) {
        List<WaveEntity> list = waveService.list(data);
        for (WaveEntity wave : list) {
            refreshStatus(wave);
        }
        return success(list);
    }

    @Operation(summary = "波次详情")
    @GetMapping("/{id}")
    public R<WaveEntity> get(@PathVariable Long id) {
        WaveEntity wave = requireFound(waveService.getById(id));
        refreshStatus(wave);
        return success(wave);
    }

    @Operation(summary = "波次详情（含出库单、拣货任务与合并清单）")
    @GetMapping("/detail/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        WaveEntity wave = requireFound(waveService.getById(id));
        refreshStatus(wave);

        List<OutboundEntity> orders = ordersOf(wave);
        List<PickingEntity> tasks = tasksOf(wave.getCode());
        Map<Long, PickingEntity> taskByMaster = new HashMap<>();
        for (PickingEntity task : tasks) {
            taskByMaster.put(task.getMasterId(), task);
        }
        Map<Long, OutboundEntity> orderById = new HashMap<>();
        for (OutboundEntity order : orders) {
            orderById.put(order.getId(), order);
        }

        List<OutboundListEntity> lists = new ArrayList<>();
        if (!orders.isEmpty()) {
            List<Long> ids = orders.stream().map(OutboundEntity::getId).toList();
            lists = outboundListService.lambdaQuery()
                    .in(OutboundListEntity::getMasterId, ids)
                    .orderByAsc(OutboundListEntity::getMasterId)
                    .orderByAsc(OutboundListEntity::getGoodsCode)
                    .list();
        }
        Map<Long, StockEntity> stocks = new HashMap<>();
        List<Long> stockIds = lists.stream().map(OutboundListEntity::getStockId)
                .filter(Objects::nonNull).distinct().toList();
        if (!stockIds.isEmpty()) {
            for (StockEntity stock : stockService.lambdaQuery().in(StockEntity::getId, stockIds).list()) {
                stocks.put(stock.getId(), stock);
            }
        }

        Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
        for (OutboundListEntity item : lists) {
            StockEntity stock = item.getStockId() == null ? null : stocks.get(item.getStockId());
            String key = item.getStockId() != null
                    ? "S" + item.getStockId()
                    : "G" + item.getGoodsId() + "_" + (item.getBatchNo() == null ? "" : item.getBatchNo());
            Map<String, Object> group = groups.computeIfAbsent(key, k -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("key", k);
                row.put("stockId", item.getStockId());
                row.put("locationCode", stock == null ? "" : blankToEmpty(stock.getLocationCode()));
                row.put("locationName", stock == null ? "" : blankToEmpty(stock.getLocationName()));
                row.put("goodsId", item.getGoodsId());
                row.put("goodsCode", item.getGoodsCode());
                row.put("goodsName", item.getGoodsName());
                row.put("batchNo", stock != null ? blankToEmpty(stock.getBatchNo()) : item.getBatchNo());
                row.put("planNum", BigDecimal.ZERO);
                row.put("children", new ArrayList<Map<String, Object>>());
                return row;
            });
            BigDecimal plan = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
            group.put("planNum", ((BigDecimal) group.get("planNum")).add(plan));
            OutboundEntity order = orderById.get(item.getMasterId());
            PickingEntity task = order == null ? null : taskByMaster.get(order.getId());
            Map<String, Object> child = new LinkedHashMap<>();
            child.put("key", "L" + item.getId());
            child.put("outboundId", item.getMasterId());
            child.put("outboundCode", order == null ? "" : order.getCode());
            child.put("pickingTaskId", task == null ? null : task.getId());
            child.put("pickingTaskCode", task == null ? "" : task.getCode());
            child.put("goodsCode", item.getGoodsCode());
            child.put("goodsName", item.getGoodsName());
            child.put("batchNo", stock != null ? blankToEmpty(stock.getBatchNo()) : item.getBatchNo());
            child.put("planNum", plan);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> children = (List<Map<String, Object>>) group.get("children");
            children.add(child);
        }
        List<Map<String, Object>> groupRows = new ArrayList<>(groups.values());
        groupRows.sort(Comparator
                .comparing((Map<String, Object> row) -> String.valueOf(row.get("locationCode")))
                .thenComparing(row -> String.valueOf(row.get("goodsCode"))));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", wave);
        result.put("orders", orders);
        result.put("tasks", tasks);
        result.put("groups", groupRows);
        return success(result);
    }

    @Operation(summary = "新建波次并释放拣货任务")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<WaveEntity> create(@RequestBody Map<String, Object> body) {
        List<Long> ids = parseIds(body.get("ids"));
        if (ids.size() < 2) {
            throw new BizException("波次至少选择 2 张出库单");
        }
        List<OutboundEntity> orders = new ArrayList<>();
        for (Long id : ids) {
            OutboundEntity order = outboundService.getById(id);
            if (order == null) {
                throw new BizException("出库单不存在：" + id);
            }
            if (order.getStatus() == null || order.getStatus() != 1) {
                throw new BizException("仅新建状态出库单可加入波次：" + order.getCode());
            }
            if (order.getWaveCode() != null && !order.getWaveCode().isBlank()) {
                throw new BizException("出库单已在波次中：" + order.getCode());
            }
            orders.add(order);
        }
        OutboundEntity first = orders.get(0);
        for (OutboundEntity order : orders) {
            if (!Objects.equals(first.getWarehouseId(), order.getWarehouseId())) {
                throw new BizException("同一波次只能包含同一仓库的出库单");
            }
            if (!Objects.equals(first.getOwnerId(), order.getOwnerId())) {
                throw new BizException("同一波次只能包含同一货主的出库单");
            }
        }

        // 复用原有出库拣货分配：锁库存、按 FEFO 拆行、生成一单一拣货任务。
        outboundController.picking(ids);

        List<PickingEntity> tasks = pickingService.lambdaQuery()
                .in(PickingEntity::getMasterId, ids)
                .list();
        if (tasks.isEmpty()) {
            throw new BizException("波次拣货任务生成失败，请刷新后重试");
        }
        BigDecimal pickingNum = BigDecimal.ZERO;
        for (PickingEntity task : tasks) {
            pickingNum = pickingNum.add(task.getPickingNum() == null ? BigDecimal.ZERO : task.getPickingNum());
        }

        String code = codeFactory.nextCode(CodeConstant.WAVE);
        WaveEntity wave = new WaveEntity();
        wave.setCode(code);
        wave.setWarehouseId(first.getWarehouseId());
        wave.setWarehouseName(first.getWarehouseName());
        wave.setOwnerId(first.getOwnerId());
        wave.setOwnerName(first.getOwnerName());
        wave.setStatus(1);
        wave.setOrderNum(orders.size());
        wave.setPickingNum(pickingNum);
        wave.setRealNum(BigDecimal.ZERO);
        wave.setDifferenceNum(BigDecimal.ZERO);
        wave.setRemark(body.get("remark") == null ? "波次合并拣货" : String.valueOf(body.get("remark")));
        waveService.save(wave);

        outboundService.lambdaUpdate()
                .in(OutboundEntity::getId, ids)
                .set(OutboundEntity::getWaveCode, code)
                .set(OutboundEntity::getWaveStatus, 1)
                .update();
        pickingService.lambdaUpdate()
                .in(PickingEntity::getMasterId, ids)
                .set(PickingEntity::getWaveCode, code)
                .set(PickingEntity::getStatus, 1)
                .update();
        return success(wave);
    }

    @Operation(summary = "完成波次（按分配数量整单拣货）")
    @PutMapping("/{id}/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<WaveEntity> complete(@PathVariable Long id) {
        WaveEntity wave = requireFound(waveService.getById(id));
        if (wave.getStatus() != null && wave.getStatus() == 2) {
            return success(wave);
        }
        if (wave.getStatus() != null && wave.getStatus() == 3) {
            throw new BizException("波次已取消，不能完成");
        }
        List<PickingEntity> tasks = tasksOf(wave.getCode());
        if (tasks.isEmpty()) {
            throw new BizException("波次下没有拣货任务");
        }
        BigDecimal realTotal = BigDecimal.ZERO;
        for (PickingEntity task : tasks) {
            if (task.getStatus() != null && task.getStatus() == 3) {
                throw new BizException("拣货任务已取消：" + task.getCode());
            }
            if (task.getStatus() != null && task.getStatus() == 2) {
                realTotal = realTotal.add(task.getRealNum() == null ? BigDecimal.ZERO : task.getRealNum());
                continue;
            }
            BigDecimal plan = task.getPickingNum() == null ? BigDecimal.ZERO : task.getPickingNum();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", task.getId());
            data.put("realNum", plan);
            pickingController.complete(data);
            realTotal = realTotal.add(plan);
        }
        BigDecimal planTotal = wave.getPickingNum() == null ? BigDecimal.ZERO : wave.getPickingNum();
        wave.setStatus(2);
        wave.setRealNum(realTotal);
        wave.setDifferenceNum(planTotal.subtract(realTotal));
        waveService.updateById(wave);
        return success(wave);
    }

    @Operation(summary = "取消波次并释放库存")
    @PutMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        WaveEntity wave = requireFound(waveService.getById(id));
        if (wave.getStatus() != null && wave.getStatus() == 3) {
            return success();
        }
        if (wave.getStatus() != null && wave.getStatus() == 2) {
            throw new BizException("波次已完成，不能取消");
        }
        String reason = body == null || body.get("reason") == null
                ? "波次取消" : String.valueOf(body.get("reason"));
        for (OutboundEntity order : ordersOf(wave)) {
            if (order.getStatus() != null && order.getStatus() == 3) {
                continue;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", order.getId());
            data.put("reason", reason);
            outboundController.cancel(data);
        }
        wave.setStatus(3);
        waveService.updateById(wave);
        return success();
    }

    private List<OutboundEntity> ordersOf(WaveEntity wave) {
        if (wave.getCode() == null || wave.getCode().isBlank()) {
            return List.of();
        }
        return outboundService.lambdaQuery()
                .eq(OutboundEntity::getWaveCode, wave.getCode())
                .orderByAsc(OutboundEntity::getCode)
                .list();
    }

    private List<PickingEntity> tasksOf(String waveCode) {
        if (waveCode == null || waveCode.isBlank()) {
            return List.of();
        }
        return pickingService.lambdaQuery()
                .eq(PickingEntity::getWaveCode, waveCode)
                .orderByAsc(PickingEntity::getCode)
                .list();
    }

    private void refreshStatus(WaveEntity wave) {
        if (wave == null || wave.getStatus() == null || wave.getStatus() == 3) {
            return;
        }
        List<PickingEntity> tasks = tasksOf(wave.getCode());
        if (tasks.isEmpty()) {
            return;
        }
        boolean allDone = tasks.stream().allMatch(task -> task.getStatus() != null && task.getStatus() == 2);
        boolean allCancel = tasks.stream().allMatch(task -> task.getStatus() != null && task.getStatus() == 3);
        Integer target = allDone ? 2 : allCancel ? 3 : 1;
        BigDecimal real = tasks.stream()
                .map(task -> task.getRealNum() == null ? BigDecimal.ZERO : task.getRealNum())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!Objects.equals(target, wave.getStatus()) || real.compareTo(wave.getRealNum() == null ? BigDecimal.ZERO : wave.getRealNum()) != 0) {
            WaveEntity update = new WaveEntity();
            update.setId(wave.getId());
            update.setStatus(target);
            update.setRealNum(real);
            update.setDifferenceNum((wave.getPickingNum() == null ? BigDecimal.ZERO : wave.getPickingNum()).subtract(real));
            waveService.updateById(update);
            wave.setStatus(target);
            wave.setRealNum(real);
            wave.setDifferenceNum(update.getDifferenceNum());
        }
    }

    private List<Long> parseIds(Object body) {
        List<Long> ids = new ArrayList<>();
        if (body instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    ids.add(Long.valueOf(String.valueOf(item)));
                }
            }
        }
        return ids.stream().distinct().toList();
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value;
    }
}
