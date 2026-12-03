package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.AreaEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.service.AreaService;
import com.itxinfei.xfwms.service.LocationService;
import com.itxinfei.xfwms.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
    private final StockService stockService;
    private final com.itxinfei.xfwms.service.LocationLockService locationLockService;

    public LocationController(LocationService locationService, AreaService areaService,
                              StockService stockService,
                              com.itxinfei.xfwms.service.LocationLockService locationLockService) {
        this.locationService = locationService;
        this.areaService = areaService;
        this.stockService = stockService;
        this.locationLockService = locationLockService;
    }

    @Operation(summary = "分页查询库位")
    @GetMapping("/pageDetail")
    public R<IPage<LocationEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<LocationEntity> page = getPage();
        IPage<LocationEntity> result = locationService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        markLocked(page.getRecords());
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
        List<LocationEntity> rows = locationService.list(data);
        markLocked(rows);
        return success(rows);
    }

    @Operation(summary = "库位详情")
    @GetMapping("/{id}")
    public R<LocationEntity> get(@PathVariable Long id) {
        return success(requireFound(locationService.getById(id)));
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
        validateLocation(data, null);
        locationService.save(data);
        adjustAreaCount(data.getAreaId(), 1);
        return success(data);
    }

    @Operation(summary = "修改库位")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) LocationEntity data) {
        if (data.getId() != null && locationLockService.isLocationLocked(data.getId())) {
            throw new BizException("库位正在盘点锁定，禁止修改");
        }
        // status=3 是列表接口用于展示盘点锁的临时值，不写回库位表
        if (data.getStatus() != null && data.getStatus() == 3) {
            data.setStatus(null);
        }
        LocationEntity old = locationService.getById(data.getId());
        LocationEntity merged = mergeLocation(old, data);
        validateLocation(merged, data.getId());
        locationService.updateById(data);
        if (old != null && merged.getAreaId() != null && !merged.getAreaId().equals(old.getAreaId())) {
            adjustAreaCount(old.getAreaId(), -1);
            adjustAreaCount(merged.getAreaId(), 1);
        }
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
        if (locationLockService.isLocationLocked(location.getId())) {
            throw new BizException("库位正在盘点锁定，禁止删除");
        }
        long stockCount = stockService.lambdaQuery()
                .eq(StockEntity::getLocationId, id)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .count();
        if (stockCount > 0) {
            throw new BizException("库位仍有库存，不能删除");
        }
        locationService.removeById(id);
        adjustAreaCount(location.getAreaId(), -1);
        return success();
    }

    private void validateLocation(LocationEntity data, Long selfId) {
        if (data.getAreaId() == null) {
            throw new BizException("所属库区不能为空");
        }
        if (data.getCode() == null || data.getCode().isBlank()) {
            throw new BizException("库位编码不能为空");
        }
        long sameCode = locationService.lambdaQuery()
                .eq(LocationEntity::getAreaId, data.getAreaId())
                .eq(LocationEntity::getCode, data.getCode())
                .ne(selfId != null, LocationEntity::getId, selfId)
                .count();
        if (sameCode > 0) {
            throw new BizException(1003, "同库区下库位编码重复：" + data.getCode());
        }
        if (data.getRowNo() != null && data.getColNo() != null && data.getLayerNo() != null) {
            long sameCoordinate = locationService.lambdaQuery()
                    .eq(LocationEntity::getAreaId, data.getAreaId())
                    .eq(LocationEntity::getRowNo, data.getRowNo())
                    .eq(LocationEntity::getColNo, data.getColNo())
                    .eq(LocationEntity::getLayerNo, data.getLayerNo())
                    .ne(selfId != null, LocationEntity::getId, selfId)
                    .count();
            if (sameCoordinate > 0) {
                throw new BizException(1001, "同库区下行列层坐标重复："
                        + data.getRowNo() + "/" + data.getColNo() + "/" + data.getLayerNo());
            }
        }
    }

    private LocationEntity mergeLocation(LocationEntity old, LocationEntity update) {
        if (old == null) {
            return update;
        }
        LocationEntity merged = new LocationEntity();
        merged.setAreaId(update.getAreaId() == null ? old.getAreaId() : update.getAreaId());
        merged.setCode(update.getCode() == null ? old.getCode() : update.getCode());
        merged.setRowNo(update.getRowNo() == null ? old.getRowNo() : update.getRowNo());
        merged.setColNo(update.getColNo() == null ? old.getColNo() : update.getColNo());
        merged.setLayerNo(update.getLayerNo() == null ? old.getLayerNo() : update.getLayerNo());
        return merged;
    }

    @Operation(summary = "库位Excel批量导入")
    @PostMapping("/upload")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(required = false) Long areaId,
                                         @RequestParam(required = false) Long warehouseId) {
        if (file == null || file.isEmpty()) {
            throw new BizException("导入文件不能为空");
        }
        if (file.getSize() > 50L * 1024 * 1024) {
            throw new BizException("文件不能超过 50MB");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw new BizException("仅支持 xlsx/xls 文件");
        }
        List<Map<String, String>> errors = new ArrayList<>();
        int success = 0;
        Map<Long, Integer> areaDelta = new HashMap<>();
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Map<String, Integer> headers = readHeaders(sheet.getRow(0), formatter);
            if (!headers.containsKey("code") && !headers.containsKey("编码")) {
                throw new BizException("缺少“编码”列");
            }
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isBlankRow(row, formatter)) {
                    continue;
                }
                int excelRow = i + 1;
                try {
                    String code = cell(row, headers, formatter, "code", "编码");
                    if (code == null || code.isBlank()) {
                        throw new IllegalArgumentException("编码为空");
                    }
                    Long rowAreaId = longCell(row, headers, formatter, "areaId", "库区ID");
                    Long rowWarehouseId = longCell(row, headers, formatter, "warehouseId", "仓库ID");
                    Long finalAreaId = rowAreaId != null ? rowAreaId : areaId;
                    Long finalWarehouseId = rowWarehouseId != null ? rowWarehouseId : warehouseId;
                    if (finalAreaId == null) {
                        throw new IllegalArgumentException("库区ID为空（可在导入参数中指定 areaId）");
                    }
                    if (finalWarehouseId == null) {
                        AreaEntity area = areaService.getById(finalAreaId);
                        if (area == null) {
                            throw new IllegalArgumentException("库区不存在: " + finalAreaId);
                        }
                        finalWarehouseId = area.getWarehouseId();
                    }
                    LocationEntity data = new LocationEntity();
                    data.setCode(code.trim());
                    data.setName(defaultString(cell(row, headers, formatter, "name", "名称"), code));
                    data.setWarehouseId(finalWarehouseId);
                    data.setAreaId(finalAreaId);
                    data.setRowNo(intCell(row, headers, formatter, "rowNo", "行", 1));
                    data.setColNo(intCell(row, headers, formatter, "colNo", "列", 1));
                    data.setLayerNo(intCell(row, headers, formatter, "layerNo", "层", 1));
                    data.setType(defaultString(cell(row, headers, formatter, "type", "类型"), "STORAGE"));
                    data.setMaxVolume(decimalCell(row, headers, formatter, "maxVolume", "容积"));
                    data.setMaxWeight(decimalCell(row, headers, formatter, "maxWeight", "承重"));
                    data.setMaxNum(intCell(row, headers, formatter, "maxNum", "最大件数", 0));
                    data.setStatus(intCell(row, headers, formatter, "status", "状态", 1));
                    data.setRemark(cell(row, headers, formatter, "remark", "备注"));

                    if (locationService.lambdaQuery()
                            .eq(LocationEntity::getAreaId, finalAreaId)
                            .eq(LocationEntity::getCode, data.getCode()).count() > 0) {
                        throw new IllegalArgumentException("同库区下编码重复: " + data.getCode());
                    }
                    if (locationService.lambdaQuery()
                            .eq(LocationEntity::getAreaId, finalAreaId)
                            .eq(LocationEntity::getRowNo, data.getRowNo())
                            .eq(LocationEntity::getColNo, data.getColNo())
                            .eq(LocationEntity::getLayerNo, data.getLayerNo()).count() > 0) {
                        throw new IllegalArgumentException("行列层坐标重复: " + data.getRowNo() + "/" + data.getColNo() + "/" + data.getLayerNo());
                    }
                    locationService.save(data);
                    success++;
                    areaDelta.merge(finalAreaId, 1, Integer::sum);
                } catch (Exception e) {
                    Map<String, String> error = new LinkedHashMap<>();
                    error.put("row", String.valueOf(excelRow));
                    error.put("message", e.getMessage());
                    errors.add(error);
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("库位导入失败", e);
            throw new BizException("导入失败: " + e.getMessage());
        }
        areaDelta.forEach((id, delta) -> adjustAreaCount(id, delta));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", success);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        return success(result);
    }

    private Map<String, Integer> readHeaders(Row headerRow, DataFormatter formatter) {
        Map<String, Integer> headers = new HashMap<>();
        if (headerRow == null) {
            return headers;
        }
        for (Cell cell : headerRow) {
            String text = formatter.formatCellValue(cell).trim();
            if (!text.isEmpty()) {
                headers.put(text, cell.getColumnIndex());
                headers.put(text.toLowerCase(), cell.getColumnIndex());
            }
        }
        return headers;
    }

    private String cell(Row row, Map<String, Integer> headers, DataFormatter formatter, String en, String cn) {
        Integer index = headers.get(en);
        if (index == null) {
            index = headers.get(en.toLowerCase());
        }
        if (index == null) {
            index = headers.get(cn);
        }
        if (index == null) {
            return null;
        }
        Cell cell = row.getCell(index);
        return cell == null ? null : formatter.formatCellValue(cell).trim();
    }

    private Long longCell(Row row, Map<String, Integer> headers, DataFormatter formatter, String en, String cn) {
        String value = cell(row, headers, formatter, en, cn);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数字格式错误: " + value);
        }
    }

    private int intCell(Row row, Map<String, Integer> headers, DataFormatter formatter, String en, String cn, int defaultValue) {
        String value = cell(row, headers, formatter, en, cn);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return (int) Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数字格式错误: " + value);
        }
    }

    private BigDecimal decimalCell(Row row, Map<String, Integer> headers, DataFormatter formatter, String en, String cn) {
        String value = cell(row, headers, formatter, en, cn);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数字格式错误: " + value);
        }
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String defaultString(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private void markLocked(List<LocationEntity> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        java.util.Set<Long> locked = locationLockService.lockedLocationIds();
        for (LocationEntity row : rows) {
            if (locked.contains(row.getId())) {
                row.setStatus(3);
            }
        }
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
