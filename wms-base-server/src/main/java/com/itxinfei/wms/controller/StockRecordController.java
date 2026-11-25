package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.StockRecordEntity;
import com.itxinfei.wms.service.StockRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 库存流水（只读为主，保留通用 CRUD 兼容前端旧调用）
 */
@RestController
@RequestMapping("/stockRecord")
@Tag(name = "库存流水")
public class StockRecordController extends BaseController {

    private final StockRecordService stockRecordService;

    public StockRecordController(StockRecordService stockRecordService) {
        this.stockRecordService = stockRecordService;
    }

    @Operation(summary = "分页查询库存流水")
    @GetMapping("/page")
    public R<Page<StockRecordEntity>> page(@RequestParam Map<String, Object> data) {
        Page<StockRecordEntity> page = getPage();
        IPage<StockRecordEntity> result = stockRecordService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询库存流水")
    @GetMapping("/list")
    public R<List<StockRecordEntity>> list(@RequestParam Map<String, Object> data) {
        return success(stockRecordService.list(data));
    }

    @Operation(summary = "库存流水详情")
    @GetMapping("/{id}")
    public R<StockRecordEntity> get(@PathVariable Long id) {
        return success(requireFound(stockRecordService.getById(id)));
    }

    @Operation(summary = "新增库存流水")
    @PostMapping
    public R<StockRecordEntity> save(@RequestBody StockRecordEntity data) {
        stockRecordService.save(data);
        return success(data);
    }

    @Operation(summary = "修改库存流水")
    @PutMapping
    public R<Void> update(@RequestBody StockRecordEntity data) {
        stockRecordService.updateById(data);
        return success();
    }

    @Operation(summary = "删除库存流水")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        stockRecordService.removeById(id);
        return success();
    }
}
