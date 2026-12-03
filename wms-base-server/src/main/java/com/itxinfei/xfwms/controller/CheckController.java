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

import java.util.*;

/**
 * 盘点单
 */
@RestController
@RequestMapping("/check")
@Tag(name = "盘点单")
public class CheckController extends BaseController {

    private final CheckService checkService;
    private final CheckListService checkListService;
    private final CheckTaskService checkTaskService;
    private final WarehouseService warehouseService;
    private final AreaService areaService;
    private final OwnerService ownerService;
    private final com.itxinfei.xfwms.factory.CodeFactory codeFactory;
    private final LocationLockService locationLockService;

    public CheckController(CheckService checkService, CheckListService checkListService,
                           CheckTaskService checkTaskService, WarehouseService warehouseService,
                           AreaService areaService, OwnerService ownerService,
                           com.itxinfei.xfwms.factory.CodeFactory codeFactory,
                           LocationLockService locationLockService) {
        this.checkService = checkService;
        this.checkListService = checkListService;
        this.checkTaskService = checkTaskService;
        this.warehouseService = warehouseService;
        this.areaService = areaService;
        this.ownerService = ownerService;
        this.codeFactory = codeFactory;
        this.locationLockService = locationLockService;
    }

    @Operation(summary = "分页查询盘点单")
    @GetMapping("/page")
    public R<Page<CheckEntity>> page(@RequestParam Map<String, Object> data) {
        Page<CheckEntity> page = getPage();
        IPage<CheckEntity> result = checkService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询盘点单（含任务）")
    @GetMapping("/pageDetail")
    public R<Page<CheckEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "全部盘点单")
    @GetMapping("/list")
    public R<List<CheckEntity>> list(@RequestParam Map<String, Object> data) {
        return success(checkService.list(data));
    }

    @Operation(summary = "盘点单详情")
    @GetMapping("/{id}")
    public R<CheckEntity> get(@PathVariable Long id) {
        return success(requireFound(checkService.getById(id)));
    }

    @Operation(summary = "盘点单详情（含清单与任务）")
    @GetMapping("/detail/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        CheckEntity header = checkService.getById(id);
        if (header == null) {
            throw new BizException("盘点单不存在");
        }
        List<CheckListEntity> lists = checkListService.lambdaQuery()
                .eq(CheckListEntity::getMasterId, id).list();
        List<CheckTaskEntity> tasks = checkTaskService.lambdaQuery()
                .eq(CheckTaskEntity::getMasterId, id).orderByDesc(CheckTaskEntity::getCreateTime).list();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", header);
        result.put("lists", lists);
        result.put("id1List", lists);
        result.put("id2List", lists);
        result.put("checkTaskEntity1", tasks.isEmpty() ? null : tasks.get(tasks.size() - 1));
        result.put("checkTaskEntity2", tasks.isEmpty() ? null : tasks.get(0));
        return success(result);
    }

    @Operation(summary = "新增盘点单")
    @PostMapping
    public R<CheckEntity> save(@RequestBody CheckEntity data) {
        if (data.getCode() == null || data.getCode().isBlank()) {
            data.setCode(codeFactory.nextCode(com.itxinfei.xfwms.common.constants.CodeConstant.CHECK));
        }
        fillNames(data);
        data.setStatus(1);
        data.setGoodsTotal(0);
        data.setLocationTotal(0);
        checkService.save(data);
        return success(data);
    }

    @Operation(summary = "修改盘点单")
    @PutMapping
    public R<Void> update(@RequestBody CheckEntity data) {
        CheckEntity check = checkService.getById(data.getId());
        if (check == null) {
            throw new BizException("盘点单不存在");
        }
        if (check.getStatus() != 1) {
            throw new BizException("仅新建状态可修改");
        }
        fillNames(data);
        checkService.updateById(data);
        return success();
    }

    @Operation(summary = "删除盘点单")
    @DeleteMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@RequestParam Long id) {
        CheckEntity check = checkService.getById(id);
        if (check == null) {
            return success();
        }
        if (check.getStatus() != 1 && check.getStatus() != 6) {
            throw new BizException("已开始盘点的单据不能删除");
        }
        checkListService.lambdaUpdate().eq(CheckListEntity::getMasterId, id).remove();
        checkTaskService.lambdaUpdate().eq(CheckTaskEntity::getMasterId, id).remove();
        locationLockService.releaseForCheck(id);
        checkService.removeById(id);
        return success();
    }

    @Operation(summary = "取消盘点单")
    @PutMapping("/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        CheckEntity check = checkService.getById(id);
        if (check == null) {
            throw new BizException("盘点单不存在");
        }
        CheckEntity update = new CheckEntity();
        update.setId(id);
        update.setStatus(6);
        update.setReason(data.get("reason") == null ? "手工取消" : String.valueOf(data.get("reason")));
        checkService.updateById(update);
        locationLockService.releaseForCheck(id);
        return success();
    }

    @Operation(summary = "生成盘点任务")
    @PostMapping("/task")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> task(@RequestBody Object body) {
        List<String> results = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (Long id : parseIds(body)) {
            try {
                results.add(createTasks(id));
            } catch (Exception e) {
                errors.add(e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("results", results);
        result.put("errors", errors);
        return success(result);
    }

    private String createTasks(Long id) {
        CheckEntity check = checkService.getById(id);
        if (check == null) {
            throw new BizException("盘点单不存在：" + id);
        }
        if (check.getStatus() != 1) {
            throw new BizException("仅新建状态可生成任务：" + check.getCode());
        }
        List<CheckListEntity> lists = checkListService.lambdaQuery()
                .eq(CheckListEntity::getMasterId, id).list();
        if (lists.isEmpty()) {
            throw new BizException("盘点清单为空：" + check.getCode());
        }
        Map<String, List<CheckListEntity>> groups = new LinkedHashMap<>();
        for (CheckListEntity item : lists) {
            String key = item.getWarehouseName() + "|" + item.getAreaName() + "|" + item.getOwnerName();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        for (List<CheckListEntity> group : groups.values()) {
            CheckListEntity first = group.get(0);
            CheckTaskEntity task = new CheckTaskEntity();
            task.setCode(codeFactory.nextCode(com.itxinfei.xfwms.common.constants.CodeConstant.CHECKTASK));
            task.setMasterId(id);
            task.setCheckCode(check.getCode());
            task.setType("first");
            task.setCheckNum(1);
            task.setDimension(check.getDimension());
            task.setWarehouseId(check.getWarehouseId());
            task.setWarehouseName(first.getWarehouseName());
            task.setAreaId(null);
            task.setAreaName(first.getAreaName());
            task.setOwnerId(check.getOwnerId());
            task.setOwnerName(first.getOwnerName());
            task.setStockTotal(group.size());
            task.setCheckTotal(0);
            task.setDifferenceNum(0);
            task.setPlanTaskTime(check.getPlanCheckTime());
            task.setStatus(0);
            checkTaskService.save(task);
            for (CheckListEntity item : group) {
                CheckListEntity update = new CheckListEntity();
                update.setId(item.getId());
                update.setTaskId(task.getId());
                update.setStatus(1);
                checkListService.updateById(update);
            }
        }
        CheckEntity update = new CheckEntity();
        update.setId(id);
        update.setStatus(2);
        update.setLocationTotal(groups.size());
        update.setGoodsTotal(lists.size());
        checkService.updateById(update);
        return check.getCode();
    }

    private void fillNames(CheckEntity data) {
        WarehouseEntity warehouse = data.getWarehouseId() == null ? null : warehouseService.getById(data.getWarehouseId());
        if (warehouse != null) {
            data.setWarehouseCode(warehouse.getCode());
            data.setWarehouseName(warehouse.getName());
        }
        AreaEntity area = data.getAreaId() == null ? null : areaService.getById(data.getAreaId());
        if (area != null) {
            data.setAreaName(area.getName());
        }
        OwnerEntity owner = data.getOwnerId() == null ? null : ownerService.getById(data.getOwnerId());
        if (owner != null) {
            data.setOwnerName(owner.getName());
        }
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
}
