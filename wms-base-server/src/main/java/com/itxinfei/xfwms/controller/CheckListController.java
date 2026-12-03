package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * 盘点清单
 */
@RestController
@RequestMapping("/checkList")
@Tag(name = "盘点清单")
public class CheckListController extends BaseController {

    private final CheckListService checkListService;
    private final CheckService checkService;
    private final CheckTaskService checkTaskService;
    private final StockService stockService;
    private final GoodsService goodsService;
    private final LocationLockService locationLockService;

    public CheckListController(CheckListService checkListService, CheckService checkService,
                               CheckTaskService checkTaskService,
                               StockService stockService, GoodsService goodsService,
                               LocationLockService locationLockService) {
        this.checkListService = checkListService;
        this.checkService = checkService;
        this.checkTaskService = checkTaskService;
        this.stockService = stockService;
        this.goodsService = goodsService;
        this.locationLockService = locationLockService;
    }

    @Operation(summary = "分页查询盘点清单")
    @GetMapping("/page")
    public R<Page<CheckListEntity>> page(@RequestParam Map<String, Object> data) {
        Page<CheckListEntity> page = getPage();
        IPage<CheckListEntity> result = checkListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询盘点清单明细")
    @GetMapping("/pageDetail")
    public R<Page<CheckListEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<CheckListEntity> page = getPage();
        IPage<CheckListEntity> result = checkListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        hideBookForBlindTask(page.getRecords(), data.get("masterId"), data.get("status"), null);
        return success(page);
    }

    @Operation(summary = "全部盘点清单")
    @GetMapping("/list")
    public R<List<CheckListEntity>> list(@RequestParam Map<String, Object> data) {
        List<CheckListEntity> rows = checkListService.list(data);
        hideBookForBlindTask(rows, null, null, data.get("taskId"));
        return success(rows);
    }

    @Operation(summary = "盘点清单详情")
    @GetMapping("/{id}")
    public R<CheckListEntity> get(@PathVariable Long id) {
        CheckListEntity row = requireFound(checkListService.getById(id));
        if (blindOngoing(row.getTaskId())) {
            hideBook(row);
        }
        return success(row);
    }

    @Operation(summary = "新增盘点清单")
    @PostMapping
    public R<CheckListEntity> save(@RequestBody CheckListEntity data) {
        checkListService.save(data);
        return success(data);
    }

    @Operation(summary = "修改盘点清单（录入实盘数量）")
    @PutMapping
    public R<Void> update(@RequestBody CheckListEntity data) {
        CheckListEntity item = checkListService.getById(data.getId());
        if (item == null) {
            throw new BizException("盘点清单不存在");
        }
        if (data.getCheckNum() == null) {
            throw new BizException("请填写实盘数量");
        }
        BigDecimal checkNum = data.getCheckNum();
        BigDecimal stockNum = item.getStockNum() == null ? BigDecimal.ZERO : item.getStockNum();
        CheckListEntity update = new CheckListEntity();
        update.setId(item.getId());
        update.setCheckNum(checkNum);
        update.setDifferenceNum(checkNum.subtract(stockNum));
        update.setStatus(item.getTaskId() == null ? item.getStatus() : 2);
        if (data.getDiffReason() != null) {
            update.setDiffReason(data.getDiffReason());
        }
        if (data.getRemark() != null) {
            update.setRemark(data.getRemark());
        }
        checkListService.updateById(update);
        return success();
    }

    @Operation(summary = "删除盘点清单")
    @DeleteMapping
    public R<Void> delete(@RequestParam Map<String, Object> data) {
        Object ids = data.get("ids") != null ? data.get("ids") : data.get("id");
        if (ids == null) {
            return success();
        }
        List<Long> idList = new ArrayList<>();
        if (ids instanceof List<?> list) {
            for (Object item : list) {
                idList.add(Long.valueOf(String.valueOf(item)));
            }
        } else {
            for (String item : String.valueOf(ids).split(",")) {
                if (!item.isBlank()) {
                    idList.add(Long.valueOf(item.trim()));
                }
            }
        }
        checkListService.removeByIds(idList);
        return success();
    }

    @Operation(summary = "按盘点单查询清单")
    @GetMapping("/masterId")
    public R<List<CheckListEntity>> getByMaster(@RequestParam Long masterId) {
        return success(checkListService.lambdaQuery()
                .eq(CheckListEntity::getMasterId, masterId).list());
    }

    @Operation(summary = "按盘点单删除清单")
    @DeleteMapping("/masterId")
    public R<Void> deleteByMaster(@RequestParam Long masterId) {
        checkListService.lambdaUpdate().eq(CheckListEntity::getMasterId, masterId).remove();
        return success();
    }

    @Operation(summary = "批量加入盘点清单")
    @PostMapping("/batch")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        Long masterId = Long.valueOf(String.valueOf(body.get("masterId")));
        CheckEntity check = checkService.getById(masterId);
        if (check == null) {
            throw new BizException("盘点单不存在");
        }
        Object value = body.get("stockIds");
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            throw new BizException("请选择要盘点的库存");
        }
        List<Long> stockIds = new ArrayList<>();
        for (Object item : list) {
            stockIds.add(Long.valueOf(String.valueOf(item)));
        }
        List<StockEntity> stocks = stockService.listByIds(stockIds);
        List<StockEntity> newlyAdded = new ArrayList<>();
        int added = 0;
        for (StockEntity stock : stocks) {
            long exists = checkListService.lambdaQuery()
                    .eq(CheckListEntity::getMasterId, masterId)
                    .eq(CheckListEntity::getStockId, stock.getId())
                    .count();
            if (exists > 0) {
                continue;
            }
            GoodsEntity goods = goodsService.getById(stock.getGoodsId());
            CheckListEntity item = new CheckListEntity();
            item.setMasterId(masterId);
            item.setStockId(stock.getId());
            item.setWarehouseCode(stock.getWarehouseName());
            item.setWarehouseName(stock.getWarehouseName());
            item.setAreaCode(stock.getAreaName());
            item.setAreaName(stock.getAreaName());
            item.setLocationCode(stock.getLocationCode());
            item.setLocationName(stock.getLocationName());
            item.setOwnerCode(stock.getOwnerCode());
            item.setOwnerName(stock.getOwnerName());
            item.setGoodsCode(stock.getGoodsCode());
            item.setGoodsBarCode(null);
            item.setGoodsName(stock.getGoodsName());
            item.setBatchNo(stock.getBatchNo());
            item.setStockNum(stock.getTotal() == null ? BigDecimal.ZERO : stock.getTotal());
            item.setDifferenceNum(BigDecimal.ZERO);
            item.setStatus(1);
            checkListService.save(item);
            newlyAdded.add(stock);
            added++;
        }
        locationLockService.lockForCheck(masterId, check.getCode(), newlyAdded);
        CheckEntity update = new CheckEntity();
        update.setId(masterId);
        update.setGoodsTotal(checkListService.lambdaQuery()
                .eq(CheckListEntity::getMasterId, masterId).count().intValue());
        checkService.updateById(update);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("added", added);
        result.put("skipped", stockIds.size() - added);
        return success(result);
    }

    @Operation(summary = "查询已选库存 id 集合")
    @GetMapping("/stockIds")
    public R<List<Long>> stockIds(@RequestParam Long masterId) {
        return success(checkListService.lambdaQuery()
                .eq(CheckListEntity::getMasterId, masterId)
                .list()
                .stream()
                .map(CheckListEntity::getStockId)
                .toList());
    }

    private void hideBookForBlindTask(List<CheckListEntity> rows, Object masterIdValue,
                                      Object statusValue, Object taskIdValue) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Long masterId = toLong(masterIdValue);
        Integer taskStatus = toInt(statusValue);
        Long taskId = toLong(taskIdValue);
        if (taskId != null) {
            CheckTaskEntity task = checkTaskService.getById(taskId);
            if (task == null) {
                return;
            }
            masterId = task.getMasterId();
            taskStatus = task.getStatus();
        }
        if (masterId == null || taskStatus == null || taskStatus >= 2) {
            return;
        }
        CheckEntity check = checkService.getById(masterId);
        if (check == null || !Boolean.TRUE.equals(check.getBlind())) {
            return;
        }
        rows.forEach(this::hideBook);
    }

    private boolean blindOngoing(Long taskId) {
        if (taskId == null) {
            return false;
        }
        CheckTaskEntity task = checkTaskService.getById(taskId);
        if (task == null || task.getStatus() == null || task.getStatus() >= 2) {
            return false;
        }
        CheckEntity check = checkService.getById(task.getMasterId());
        return check != null && Boolean.TRUE.equals(check.getBlind());
    }

    private void hideBook(CheckListEntity row) {
        row.setStockNum(null);
        row.setDifferenceNum(null);
    }

    private Long toLong(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private Integer toInt(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        return Integer.valueOf(String.valueOf(value));
    }
}
