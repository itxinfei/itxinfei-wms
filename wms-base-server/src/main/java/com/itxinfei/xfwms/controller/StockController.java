package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.service.StockService;
import com.itxinfei.xfwms.service.StockSummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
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
    private final StockSummaryService stockSummaryService;

    public StockController(StockService stockService, StockSummaryService stockSummaryService) {
        this.stockService = stockService;
        this.stockSummaryService = stockSummaryService;
    }

    @Operation(summary = "库存健康汇总")
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) Long warehouseId,
                                          @RequestParam(required = false) Long ownerId) {
        return success(stockSummaryService.summary(warehouseId, ownerId));
    }

    @Operation(summary = "低于安全库存的货品")
    @GetMapping("/safety")
    public R<List<Map<String, Object>>> safety(@RequestParam(required = false) Long warehouseId,
                                               @RequestParam(required = false) Long ownerId) {
        return success(stockSummaryService.safety(warehouseId, ownerId));
    }

    @Operation(summary = "人工冻结库存")
    @PostMapping("/freeze")
    public R<Map<String, Object>> freeze(@RequestBody Map<String, Object> data) {
        return success(stockService.freezeManual(longValue(data.get("stockId"), "库存ID"),
                decimalValue(data.get("qty")), stringValue(data.get("reason"))));
    }

    @Operation(summary = "人工解冻库存")
    @PutMapping("/unfreeze")
    public R<Map<String, Object>> unfreeze(@RequestBody Map<String, Object> data) {
        return success(stockService.unfreezeManual(longValue(data.get("stockId"), "库存ID"),
                decimalValue(data.get("qty")), stringValue(data.get("reason"))));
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

    private Long longValue(Object value, String field) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new BizException(field + "不能为空");
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new BizException(field + "格式不正确");
        }
    }

    private BigDecimal decimalValue(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new BizException("数量不能为空");
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new BizException("数量格式不正确");
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
