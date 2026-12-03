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
 * 货主授权库位
 */
@RestController
@RequestMapping("/ownerLocation")
@Tag(name = "货主授权库位")
public class OwnerLocationController extends BaseController {

    private final OwnerLocationService ownerLocationService;
    private final OwnerService ownerService;
    private final WarehouseService warehouseService;
    private final AreaService areaService;
    private final LocationService locationService;

    public OwnerLocationController(OwnerLocationService ownerLocationService, OwnerService ownerService,
                                   WarehouseService warehouseService, AreaService areaService,
                                   LocationService locationService) {
        this.ownerLocationService = ownerLocationService;
        this.ownerService = ownerService;
        this.warehouseService = warehouseService;
        this.areaService = areaService;
        this.locationService = locationService;
    }

    @Operation(summary = "分页查询货主授权库位")
    @GetMapping("/pageDetail")
    public R<Page<OwnerLocationEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<OwnerLocationEntity> page = getPage();
        IPage<OwnerLocationEntity> result = ownerLocationService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "授权库位详情")
    @GetMapping("/{id}")
    public R<OwnerLocationEntity> get(@PathVariable Long id) {
        return success(requireFound(ownerLocationService.getById(id)));
    }

    @Operation(summary = "新增授权库位")
    @PostMapping
    public R<OwnerLocationEntity> save(@RequestBody OwnerLocationEntity data) {
        fillNames(data);
        ownerLocationService.save(data);
        return success(data);
    }

    @Operation(summary = "修改授权库位")
    @PutMapping
    public R<Void> update(@RequestBody OwnerLocationEntity data) {
        fillNames(data);
        ownerLocationService.updateById(data);
        return success();
    }

    @Operation(summary = "删除授权库位")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        ownerLocationService.removeById(id);
        return success();
    }

    @Operation(summary = "批量授权库位")
    @PostMapping("/batch")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        Long ownerId = Long.valueOf(String.valueOf(body.get("ownerId")));
        OwnerEntity owner = ownerService.getById(ownerId);
        if (owner == null) {
            throw new BizException("货主不存在");
        }
        Object value = body.get("idStrArray");
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            throw new BizException("请选择要授权的库位");
        }
        int added = 0;
        for (Object raw : list) {
            String[] parts = String.valueOf(raw).split(",");
            if (parts.length < 3) {
                continue;
            }
            Long locationId = Long.valueOf(parts[2].trim());
            long exists = ownerLocationService.lambdaQuery()
                    .eq(OwnerLocationEntity::getOwnerId, ownerId)
                    .eq(OwnerLocationEntity::getLocationId, locationId)
                    .count();
            if (exists > 0) {
                continue;
            }
            LocationEntity location = locationService.getById(locationId);
            if (location == null) {
                continue;
            }
            OwnerLocationEntity item = new OwnerLocationEntity();
            item.setOwnerId(ownerId);
            item.setOwnerCode(owner.getCode());
            item.setOwnerName(owner.getName());
            item.setWarehouseId(Long.valueOf(parts[0].trim()));
            item.setAreaId(location.getAreaId());
            item.setLocationId(location.getId());
            item.setLocationCode(location.getCode());
            item.setLocationName(location.getName());
            AreaEntity area = location.getAreaId() == null ? null : areaService.getById(location.getAreaId());
            if (area != null) {
                item.setAreaName(area.getName());
            }
            WarehouseEntity warehouse = warehouseService.getById(item.getWarehouseId());
            if (warehouse != null) {
                item.setWarehouseName(warehouse.getName());
            }
            item.setStatus(1);
            ownerLocationService.save(item);
            added++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("added", added);
        return success(result);
    }

    private void fillNames(OwnerLocationEntity data) {
        OwnerEntity owner = data.getOwnerId() == null ? null : ownerService.getById(data.getOwnerId());
        if (owner != null) {
            data.setOwnerCode(owner.getCode());
            data.setOwnerName(owner.getName());
        }
        WarehouseEntity warehouse = data.getWarehouseId() == null ? null : warehouseService.getById(data.getWarehouseId());
        if (warehouse != null) {
            data.setWarehouseName(warehouse.getName());
        }
        AreaEntity area = data.getAreaId() == null ? null : areaService.getById(data.getAreaId());
        if (area != null) {
            data.setAreaName(area.getName());
        }
        LocationEntity location = data.getLocationId() == null ? null : locationService.getById(data.getLocationId());
        if (location != null) {
            data.setLocationCode(location.getCode());
            data.setLocationName(location.getName());
        }
    }
}
