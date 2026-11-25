package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.common.base.Save;
import com.itxinfei.wms.common.base.Update;
import com.itxinfei.wms.entity.AreaEntity;
import com.itxinfei.wms.entity.LocationEntity;
import com.itxinfei.wms.service.AreaService;
import com.itxinfei.wms.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 库位
 */
@Slf4j
@RestController
@RequestMapping("/location")
@Tag(name = "库位")
public class LocationController extends BaseController {

    private final LocationService locationService;
    private final AreaService areaService;

    public LocationController(LocationService locationService, AreaService areaService) {
        this.locationService = locationService;
        this.areaService = areaService;
    }

    @Operation(summary = "分页查询库位")
    @GetMapping("/pageDetail")
    public R<IPage<LocationEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<LocationEntity> page = getPage();
        IPage<LocationEntity> result = locationService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询库位详情")
    @GetMapping("/listDetail")
    public R<IPage<LocationEntity>> listDetail(@RequestParam Map<String, Object> data) {
        return pageDetail(data);
    }

    @Operation(summary = "不分页查询库位")
    @GetMapping("/list")
    public R<List<LocationEntity>> list(@RequestParam Map<String, Object> data) {
        return success(locationService.list(data));
    }

    @Operation(summary = "库位详情")
    @GetMapping("/{id}")
    public R<LocationEntity> get(@PathVariable Long id) {
        return success(locationService.getById(id));
    }

    @Operation(summary = "新增库位")
    @PostMapping
    public R<LocationEntity> save(@RequestBody @Validated(Save.class) LocationEntity data) {
        if (data.getRowNo() == null) {
            data.setRowNo(1);
        }
        if (data.getColNo() == null) {
            data.setColNo(1);
        }
        if (data.getLayerNo() == null) {
            data.setLayerNo(1);
        }
        if (data.getType() == null || data.getType().isEmpty()) {
            data.setType("STORAGE");
        }
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        locationService.save(data);
        adjustAreaCount(data.getAreaId(), 1);
        return success(data);
    }

    @Operation(summary = "修改库位")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) LocationEntity data) {
        locationService.updateById(data);
        return success();
    }

    @Operation(summary = "删除库位")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        LocationEntity location = locationService.getById(id);
        if (location == null) {
            return success();
        }
        if (location.getStatus() != null && (location.getStatus() == 2 || location.getStatus() == 3)) {
            throw new BizException("库位已占用或锁定，不能删除");
        }
        locationService.removeById(id);
        adjustAreaCount(location.getAreaId(), -1);
        return success();
    }

    private void adjustAreaCount(Long areaId, int delta) {
        if (areaId == null) {
            return;
        }
        areaService.lambdaUpdate()
                .eq(AreaEntity::getId, areaId)
                .setSql("included_num = GREATEST(COALESCE(included_num, 0) + " + delta + ", 0)")
                .update();
    }
}
