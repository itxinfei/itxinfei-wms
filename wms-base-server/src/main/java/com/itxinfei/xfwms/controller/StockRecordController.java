package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import com.itxinfei.xfwms.service.StockRecordService;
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

    @Operation(summary = "新增库存流水（禁止手工写入）")
    @PostMapping
    public R<StockRecordEntity> save(@RequestBody StockRecordEntity data) {
        throw new BizException("库存流水由系统自动生成，不允许手工写入");
    }

    @Operation(summary = "修改库存流水（禁止）")
    @PutMapping
    public R<Void> update(@RequestBody StockRecordEntity data) {
        throw new BizException("库存流水不可修改");
    }

    @Operation(summary = "删除库存流水（禁止）")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        throw new BizException("库存流水不可删除");
    }
}
