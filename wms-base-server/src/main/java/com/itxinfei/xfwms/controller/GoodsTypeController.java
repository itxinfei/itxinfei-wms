package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.GoodsTypeEntity;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.GoodsTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 货品类型
 */
@Slf4j
@RestController
@RequestMapping("/goodsType")
@Tag(name = "货品类型")
public class GoodsTypeController extends BaseController {

    private final GoodsTypeService goodsTypeService;
    private final GoodsService goodsService;

    public GoodsTypeController(GoodsTypeService goodsTypeService, GoodsService goodsService) {
        this.goodsTypeService = goodsTypeService;
        this.goodsService = goodsService;
    }

    @Operation(summary = "分页查询货品类型")
    @GetMapping("/page")
    public R<IPage<GoodsTypeEntity>> page(@RequestParam Map<String, Object> data) {
        Page<GoodsTypeEntity> page = getPage();
        IPage<GoodsTypeEntity> result = goodsTypeService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "货品类型详情")
    @GetMapping("/{id}")
    public R<GoodsTypeEntity> get(@PathVariable Long id) {
        return success(requireFound(goodsTypeService.getById(id)));
    }

    @Operation(summary = "新增货品类型")
    @PostMapping
    public R<GoodsTypeEntity> save(@RequestBody @Validated(Save.class) GoodsTypeEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        normalizeStrategy(data);
        goodsTypeService.save(data);
        return success(data);
    }

    @Operation(summary = "修改货品类型")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) GoodsTypeEntity data) {
        normalizeStrategy(data);
        goodsTypeService.updateById(data);
        return success();
    }

    @Operation(summary = "删除货品类型")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        long count = goodsService.lambdaQuery().eq(GoodsEntity::getTypeId, id).count();
        if (count > 0) {
            throw new BizException("该类型下还有货品，不能删除");
        }
        goodsTypeService.removeById(id);
        return success();
    }

    @Operation(summary = "货品类型模糊搜索")
    @GetMapping("/vague")
    public R<List<GoodsTypeEntity>> vague(@RequestParam Map<String, Object> data) {
        String keyword = str(data.get("name"), data.get("like_name"), data.get("keyword"));
        return success(goodsTypeService.lambdaQuery()
                .like(keyword != null, GoodsTypeEntity::getName, keyword)
                .eq(GoodsTypeEntity::getStatus, 1)
                .last("limit 20")
                .list());
    }

    private void normalizeStrategy(GoodsTypeEntity data) {
        String strategy = data.getAllocationStrategy();
        if (strategy == null) {
            // 更新时未传该字段：保持原值，不把已有策略清空
            return;
        }
        if (strategy.isBlank()) {
            // 显式传空串表示跟随货主；不用 null，否则 updateById 会忽略该字段，无法清空已有策略
            data.setAllocationStrategy("");
            return;
        }
        String normalized = strategy.trim().toUpperCase();
        if (!"FIFO".equals(normalized) && !"FEFO".equals(normalized)) {
            throw new BizException("出库分配策略只能是 FIFO 或 FEFO");
        }
        data.setAllocationStrategy(normalized);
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
