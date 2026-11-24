package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.common.base.Save;
import com.itxinfei.wms.common.base.Update;
import com.itxinfei.wms.entity.GoodsEntity;
import com.itxinfei.wms.service.GoodsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 货品
 */
@Slf4j
@RestController
@RequestMapping("/goods")
@Tag(name = "货品")
public class GoodsController extends BaseController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @Operation(summary = "分页查询货品")
    @GetMapping("/pageDetail")
    public R<IPage<GoodsEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<GoodsEntity> page = getPage();
        IPage<GoodsEntity> result = goodsService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询货品")
    @GetMapping("/list")
    public R<List<GoodsEntity>> list(@RequestParam Map<String, Object> data) {
        return success(goodsService.list(data));
    }

    @Operation(summary = "货品详情")
    @GetMapping("/{id}")
    public R<GoodsEntity> get(@PathVariable Long id) {
        return success(goodsService.getById(id));
    }

    @Operation(summary = "新增货品")
    @PostMapping
    public R<GoodsEntity> save(@RequestBody @Validated(Save.class) GoodsEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        goodsService.save(data);
        return success(data);
    }

    @Operation(summary = "修改货品")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) GoodsEntity data) {
        goodsService.updateById(data);
        return success();
    }

    @Operation(summary = "删除货品")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        goodsService.removeById(id);
        return success();
    }
}
