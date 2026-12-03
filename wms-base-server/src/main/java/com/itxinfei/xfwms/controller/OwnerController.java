package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.OwnerEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.service.OwnerService;
import com.itxinfei.xfwms.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 货主
 */
@Slf4j
@RestController
@RequestMapping("/owner")
@Tag(name = "货主")
public class OwnerController extends BaseController {

    private final OwnerService ownerService;
    private final StockService stockService;

    public OwnerController(OwnerService ownerService, StockService stockService) {
        this.ownerService = ownerService;
        this.stockService = stockService;
    }

    @Operation(summary = "分页查询货主")
    @GetMapping("/page")
    public R<IPage<OwnerEntity>> page(@RequestParam Map<String, Object> data) {
        Page<OwnerEntity> page = getPage();
        IPage<OwnerEntity> result = ownerService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询货主")
    @GetMapping("/list")
    public R<List<OwnerEntity>> list(@RequestParam Map<String, Object> data) {
        return success(ownerService.list(data));
    }

    @Operation(summary = "货主详情")
    @GetMapping("/detail/{id}")
    public R<OwnerEntity> detail(@PathVariable Long id) {
        return success(requireFound(ownerService.getById(id)));
    }

    @Operation(summary = "货主详情（契约路径）")
    @GetMapping("/{id}")
    public R<OwnerEntity> get(@PathVariable Long id) {
        return success(requireFound(ownerService.getById(id)));
    }

    @Operation(summary = "新增货主")
    @PostMapping
    public R<OwnerEntity> save(@RequestBody @Validated(Save.class) OwnerEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        if (data.getAllocationStrategy() == null || data.getAllocationStrategy().isBlank()) {
            data.setAllocationStrategy("FEFO");
        }
        ownerService.save(data);
        return success(data);
    }

    @Operation(summary = "修改货主")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) OwnerEntity data) {
        ownerService.updateById(data);
        return success();
    }

    @Operation(summary = "删除货主")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        long stockCount = stockService.lambdaQuery()
                .eq(StockEntity::getOwnerId, id)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .count();
        if (stockCount > 0) {
            throw new BizException("货主仍有库存，不能删除");
        }
        ownerService.removeById(id);
        return success();
    }

    @Operation(summary = "货主模糊搜索")
    @GetMapping("/vague")
    public R<List<OwnerEntity>> vague(@RequestParam Map<String, Object> data) {
        String keyword = str(data.get("name"), data.get("like_name"), data.get("keyword"));
        return success(ownerService.lambdaQuery()
                .like(keyword != null, OwnerEntity::getName, keyword)
                .eq(OwnerEntity::getStatus, 1)
                .last("limit 20")
                .list());
    }

    private String str(Object... values) {
        for (Object value : values) {
            if (value != null && !value.toString().isBlank()) {
                return value.toString();
            }
        }
        return null;
    }
}
