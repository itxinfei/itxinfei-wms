package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.StockEntity;
import com.itxinfei.wms.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 实时库存
 */
@RestController
@RequestMapping("/stock")
@Tag(name = "实时库存")
public class StockController extends BaseController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @Operation(summary = "分页查询库存")
    @GetMapping("/page")
    public R<Page<StockEntity>> page(@RequestParam Map<String, Object> data) {
        Page<StockEntity> page = getPage();
        IPage<StockEntity> result = stockService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询库存明细")
    @GetMapping("/pageDetail")
    public R<Page<StockEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "不分页查询库存")
    @GetMapping("/list")
    public R<List<StockEntity>> list(@RequestParam Map<String, Object> data) {
        return success(stockService.list(data));
    }

    @Operation(summary = "库存详情")
    @GetMapping("/{id}")
    public R<StockEntity> get(@PathVariable Long id) {
        return success(requireFound(stockService.getById(id)));
    }

    @Operation(summary = "新增库存")
    @PostMapping
    public R<StockEntity> save(@RequestBody StockEntity data) {
        stockService.save(data);
        return success(data);
    }

    @Operation(summary = "修改库存")
    @PutMapping
    public R<Void> update(@RequestBody StockEntity data) {
        stockService.updateById(data);
        return success();
    }

    @Operation(summary = "删除库存")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        stockService.removeById(id);
        return success();
    }
}
