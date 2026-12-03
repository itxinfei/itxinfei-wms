package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.factory.CodeFactory;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 盘点任务：盘点录入完成、复盘、生成损益
 */
@RestController
@RequestMapping("/checkTask")
@Tag(name = "盘点任务")
public class CheckTaskController extends BaseController {

    private final CheckTaskService checkTaskService;
    private final CheckService checkService;
    private final CheckListService checkListService;
    private final IncreaseDecreaseService increaseDecreaseService;
    private final CodeFactory codeFactory;
    private final LocationLockService locationLockService;
    private final CheckTaskMirrorService mirrorService;
    private final IncreaseDecreaseMirrorService lossMirrorService;

    public CheckTaskController(CheckTaskService checkTaskService, CheckService checkService,
                               CheckListService checkListService,
                               IncreaseDecreaseService increaseDecreaseService,
                               CodeFactory codeFactory, LocationLockService locationLockService,
                               CheckTaskMirrorService mirrorService,
                               IncreaseDecreaseMirrorService lossMirrorService) {
        this.checkTaskService = checkTaskService;
        this.checkService = checkService;
        this.checkListService = checkListService;
        this.increaseDecreaseService = increaseDecreaseService;
        this.codeFactory = codeFactory;
        this.locationLockService = locationLockService;
        this.mirrorService = mirrorService;
        this.lossMirrorService = lossMirrorService;
    }

    @Operation(summary = "分页查询盘点任务")
    @GetMapping("/page")
    public R<Page<CheckTaskEntity>> page(@RequestParam Map<String, Object> data) {
        Page<CheckTaskEntity> page = getPage();
        IPage<CheckTaskEntity> result = checkTaskService.page(page, data);
        fillBlind(result.getRecords());
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询盘点任务明细")
    @GetMapping("/pageDetail")
    public R<Page<CheckTaskEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "全部盘点任务")
    @GetMapping("/list")
    public R<List<CheckTaskEntity>> list(@RequestParam Map<String, Object> data) {
        List<CheckTaskEntity> rows = checkTaskService.list(data);
        fillBlind(rows);
        return success(rows);
    }

    @Operation(summary = "盘点任务详情")
    @RequestMapping(value = "/{id}", method = {RequestMethod.GET, RequestMethod.POST})
    public R<CheckTaskEntity> get(@PathVariable Long id) {
        CheckTaskEntity task = requireFound(checkTaskService.getById(id));
        fillBlind(List.of(task));
        return success(task);
    }

    @Operation(summary = "新增盘点任务")
    @PostMapping
    public R<CheckTaskEntity> save(@RequestBody CheckTaskEntity data) {
        if (data.getCode() == null || data.getCode().isBlank()) {
            data.setCode(codeFactory.nextCode(CodeConstant.CHECKTASK));
        }
        if (data.getStatus() == null) {
            data.setStatus(0);
        }
        checkTaskService.save(data);
        return success(data);
    }

    @Operation(summary = "修改盘点任务")
    @PutMapping
    public R<Void> update(@RequestBody CheckTaskEntity data) {
        checkTaskService.updateById(data);
        return success();
    }

    @Operation(summary = "删除盘点任务")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        checkTaskService.removeById(id);
        return success();
    }

    @Operation(summary = "分派盘点任务")
    @PutMapping("/distribute")
    public R<Void> distribute(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        CheckTaskEntity task = checkTaskService.getById(id);
        if (task == null) {
            throw new BizException("盘点任务不存在");
        }
        if (task.getStatus() != 0 && task.getStatus() != 1) {
            throw new BizException("任务已完成或已取消");
        }
        CheckTaskEntity update = new CheckTaskEntity();
        update.setId(id);
        update.setStatus(1);
        if (data.get("personName") != null) {
            update.setPersonName(String.valueOf(data.get("personName")));
        }
        checkTaskService.updateById(update);
        return success();
    }

    @Operation(summary = "盘点完成")
    @PutMapping("/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> complete(@RequestBody Object body) {
        List<String> results = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (Long id : parseIds(body)) {
            try {
                results.add(completeTask(id));
            } catch (Exception e) {
                errors.add(e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("results", results);
        result.put("errors", errors);
        return success(result);
    }

    private String completeTask(Long id) {
        CheckTaskEntity task = checkTaskService.getById(id);
        if (task == null) {
            throw new BizException("盘点任务不存在：" + id);
        }
        if (task.getStatus() == 2) {
            return task.getCode();
        }
        List<CheckListEntity> rows = checkListService.lambdaQuery()
                .eq(CheckListEntity::getTaskId, id).list();
        if (rows.isEmpty()) {
            throw new BizException("盘点任务没有清单");
        }
        BigDecimal stockTotal = BigDecimal.ZERO;
        BigDecimal checkTotal = BigDecimal.ZERO;
        int diffCount = 0;
        for (CheckListEntity row : rows) {
            if (row.getCheckNum() == null) {
                throw new BizException("任务存在未录入的清单：" + row.getGoodsName());
            }
            stockTotal = stockTotal.add(row.getStockNum() == null ? BigDecimal.ZERO : row.getStockNum());
            checkTotal = checkTotal.add(row.getCheckNum());
            BigDecimal stockNum = row.getStockNum() == null ? BigDecimal.ZERO : row.getStockNum();
            BigDecimal diff = row.getDifferenceNum() == null
                    ? row.getCheckNum().subtract(stockNum)
                    : row.getDifferenceNum();
            if (diff.compareTo(BigDecimal.ZERO) != 0) {
                BigDecimal rate = stockNum.compareTo(BigDecimal.ZERO) == 0
                        ? BigDecimal.ONE
                        : diff.abs().divide(stockNum, 6, java.math.RoundingMode.HALF_UP);
                if (rate.compareTo(new BigDecimal("0.05")) > 0
                        && (row.getDiffReason() == null || row.getDiffReason().isBlank())) {
                    throw new BizException("差异率超过 5%，必须填写说明：" + row.getGoodsName());
                }
            }
            if (row.getDifferenceNum() != null && row.getDifferenceNum().compareTo(BigDecimal.ZERO) != 0) {
                diffCount++;
            }
        }
        mirrorService.mirror(id);
        CheckTaskEntity update = new CheckTaskEntity();
        update.setId(id);
        update.setStatus(2);
        update.setStockTotal(stockTotal.intValue());
        update.setCheckTotal(checkTotal.intValue());
        update.setDifferenceNum(diffCount);
        checkTaskService.updateById(update);

        CheckEntity check = checkService.getById(task.getMasterId());
        if (check != null) {
            Integer target = null;
            if (task.getCheckNum() != null && task.getCheckNum() == 1) {
                long unfinished = checkTaskService.lambdaQuery()
                        .eq(CheckTaskEntity::getMasterId, task.getMasterId())
                        .eq(CheckTaskEntity::getCheckNum, 1)
                        .ne(CheckTaskEntity::getStatus, 2)
                        .count();
                if (unfinished == 0) {
                    target = diffCount == 0 ? 5 : 3;
                }
            } else {
                long unfinished = checkTaskService.lambdaQuery()
                        .eq(CheckTaskEntity::getMasterId, task.getMasterId())
                        .eq(CheckTaskEntity::getCheckNum, 2)
                        .ne(CheckTaskEntity::getStatus, 2)
                        .count();
                if (unfinished == 0) {
                    target = 5;
                }
            }
            if (target != null) {
                CheckEntity checkUpdate = new CheckEntity();
                checkUpdate.setId(check.getId());
                checkUpdate.setStatus(target);
                checkService.updateById(checkUpdate);
                if (target == 5) {
                    locationLockService.releaseForCheck(check.getId());
                }
            }
        }
        return task.getCode();
    }

    @Operation(summary = "生成复盘任务")
    @PostMapping("/task")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> doubleCheck(@RequestBody Object body) {
        List<String> results = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (Long id : parseIds(body)) {
            try {
                results.add(createDoubleTask(id));
            } catch (Exception e) {
                errors.add(e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("results", results);
        result.put("errors", errors);
        return success(result);
    }

    private String createDoubleTask(Long id) {
        CheckTaskEntity first = checkTaskService.getById(id);
        if (first == null) {
            throw new BizException("盘点任务不存在：" + id);
        }
        if (first.getCheckNum() != null && first.getCheckNum() == 2) {
            throw new BizException("该任务已是复盘任务：" + first.getCode());
        }
        List<CheckListEntity> rows = checkListService.lambdaQuery()
                .eq(CheckListEntity::getTaskId, id)
                .ne(CheckListEntity::getDifferenceNum, BigDecimal.ZERO)
                .list();
        if (rows.isEmpty()) {
            throw new BizException("盘点任务无差异，无需复盘：" + first.getCode());
        }
        CheckTaskEntity second = new CheckTaskEntity();
        second.setCode(codeFactory.nextCode(CodeConstant.CHECKTASK));
        second.setMasterId(first.getMasterId());
        second.setCheckCode(first.getCheckCode());
        second.setType("second");
        second.setCheckNum(2);
        second.setDimension(first.getDimension());
        second.setWarehouseId(first.getWarehouseId());
        second.setWarehouseName(first.getWarehouseName());
        second.setAreaId(first.getAreaId());
        second.setAreaName(first.getAreaName());
        second.setOwnerId(first.getOwnerId());
        second.setOwnerName(first.getOwnerName());
        second.setStockTotal(rows.size());
        second.setCheckTotal(0);
        second.setDifferenceNum(0);
        second.setStatus(0);
        checkTaskService.save(second);
        for (CheckListEntity row : rows) {
            CheckListEntity copy = new CheckListEntity();
            copy.setMasterId(row.getMasterId());
            copy.setTaskId(second.getId());
            copy.setStockId(row.getStockId());
            copy.setWarehouseCode(row.getWarehouseCode());
            copy.setWarehouseName(row.getWarehouseName());
            copy.setAreaCode(row.getAreaCode());
            copy.setAreaName(row.getAreaName());
            copy.setLocationCode(row.getLocationCode());
            copy.setLocationName(row.getLocationName());
            copy.setOwnerCode(row.getOwnerCode());
            copy.setOwnerName(row.getOwnerName());
            copy.setGoodsCode(row.getGoodsCode());
            copy.setGoodsBarCode(row.getGoodsBarCode());
            copy.setGoodsName(row.getGoodsName());
            copy.setBatchNo(row.getBatchNo());
            copy.setStockNum(row.getStockNum());
            copy.setDifferenceNum(BigDecimal.ZERO);
            copy.setStatus(1);
            checkListService.save(copy);
        }
        CheckEntity checkUpdate = new CheckEntity();
        checkUpdate.setId(first.getMasterId());
        checkUpdate.setStatus(4);
        checkService.updateById(checkUpdate);
        return second.getCode();
    }

    @Operation(summary = "生成损益单")
    @PostMapping("/increaseDecrease")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> increaseDecrease(@RequestBody Object body) {
        List<String> results = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (Long id : parseIds(body)) {
            try {
                results.add(createLoss(id));
            } catch (Exception e) {
                errors.add(e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("results", results);
        result.put("errors", errors);
        return success(result);
    }

    private String createLoss(Long id) {
        CheckTaskEntity task = checkTaskService.getById(id);
        if (task == null) {
            throw new BizException("盘点任务不存在：" + id);
        }
        if (task.getStatus() != 2) {
            throw new BizException("盘点任务未完成，不能生成损益：" + task.getCode());
        }
        List<CheckListEntity> rows = checkListService.lambdaQuery()
                .eq(CheckListEntity::getTaskId, id)
                .ne(CheckListEntity::getDifferenceNum, BigDecimal.ZERO)
                .list();
        if (rows.isEmpty()) {
            throw new BizException("盘点任务无差异，无需生成损益：" + task.getCode());
        }
        String firstCode = null;
        for (CheckListEntity row : rows) {
            IncreaseDecreaseEntity loss = new IncreaseDecreaseEntity();
            loss.setCode(codeFactory.nextCode(CodeConstant.INCREASEDECREASE));
            firstCode = firstCode == null ? loss.getCode() : firstCode;
            loss.setTaskId(task.getId());
            loss.setTaskCode(task.getCode());
            loss.setStockId(row.getStockId());
            loss.setIdSource("PD");
            loss.setIdNum(row.getDifferenceNum());
            loss.setIdMoney(BigDecimal.ZERO);
            loss.setStatus(1);
            loss.setWarehouseName(row.getWarehouseName());
            loss.setAreaName(row.getAreaName());
            loss.setLocationName(row.getLocationName());
            loss.setOwnerName(row.getOwnerName());
            loss.setGoodsName(row.getGoodsName());
            loss.setRemark("盘点差异 " + (row.getDifferenceNum().compareTo(BigDecimal.ZERO) > 0 ? "盘盈" : "盘亏"));
            increaseDecreaseService.save(loss);
            lossMirrorService.mirror(loss);
        }
        CheckTaskEntity taskUpdate = new CheckTaskEntity();
        taskUpdate.setId(id);
        taskUpdate.setStatus(2);
        checkTaskService.updateById(taskUpdate);
        CheckEntity checkUpdate = new CheckEntity();
        checkUpdate.setId(task.getMasterId());
        checkUpdate.setStatus(5);
        checkService.updateById(checkUpdate);
        locationLockService.releaseForCheck(task.getMasterId());
        return firstCode;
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
        } else if (body != null) {
            ids.add(Long.valueOf(String.valueOf(body)));
        }
        return ids;
    }

    private void fillBlind(List<CheckTaskEntity> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        Set<Long> masterIds = new LinkedHashSet<>();
        tasks.forEach(task -> {
            if (task.getMasterId() != null) {
                masterIds.add(task.getMasterId());
            }
        });
        if (masterIds.isEmpty()) {
            return;
        }
        Map<Long, Boolean> blindByMaster = new HashMap<>();
        checkService.listByIds(masterIds).forEach(check ->
                blindByMaster.put(check.getId(), Boolean.TRUE.equals(check.getBlind())));
        tasks.forEach(task -> task.setBlind(
                Boolean.TRUE.equals(blindByMaster.get(task.getMasterId()))));
    }
}
