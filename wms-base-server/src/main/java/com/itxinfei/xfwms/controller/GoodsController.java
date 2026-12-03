package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.service.GoodsBarcodeService;
import com.itxinfei.xfwms.service.GoodsService;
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
 * 货品
 */
@Slf4j
@RestController
@RequestMapping("/goods")
@Tag(name = "货品")
public class GoodsController extends BaseController {

    private final GoodsService goodsService;
    private final GoodsBarcodeService goodsBarcodeService;
    private final StockService stockService;

    public GoodsController(GoodsService goodsService, GoodsBarcodeService goodsBarcodeService,
                           StockService stockService) {
        this.goodsService = goodsService;
        this.goodsBarcodeService = goodsBarcodeService;
        this.stockService = stockService;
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
        return success(requireFound(goodsService.getById(id)));
    }

    @Operation(summary = "新增货品")
    @PostMapping
    public R<GoodsEntity> save(@RequestBody @Validated(Save.class) GoodsEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        validateBarcode(data, null);
        goodsService.save(data);
        goodsBarcodeService.sync(data.getId(), data.getBarcode());
        return success(data);
    }

    @Operation(summary = "修改货品")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) GoodsEntity data) {
        validateBarcode(data, data.getId());
        goodsService.updateById(data);
        if (data.getBarcode() != null) {
            goodsBarcodeService.sync(data.getId(), data.getBarcode());
        }
        return success();
    }

    /**
     * 条码租户内唯一，并支持英文/中文逗号分隔的一品多码；任一条码与其他货品重复即拒绝。
     */
    private void validateBarcode(GoodsEntity data, Long selfId) {
        List<String> incoming = splitBarcode(data.getBarcode());
        if (incoming.isEmpty()) {
            return;
        }
        for (int i = 0; i < incoming.size(); i++) {
            for (int j = i + 1; j < incoming.size(); j++) {
                if (incoming.get(i).equals(incoming.get(j))) {
                    throw new BizException(1003, "条码重复：" + incoming.get(i));
                }
            }
        }
        List<GoodsEntity> existing = goodsService.lambdaQuery()
                .select(GoodsEntity::getId, GoodsEntity::getBarcode)
                .isNotNull(GoodsEntity::getBarcode)
                .ne(selfId != null, GoodsEntity::getId, selfId)
                .list();
        for (GoodsEntity goods : existing) {
            List<String> codes = splitBarcode(goods.getBarcode());
            for (String code : codes) {
                if (incoming.contains(code)) {
                    throw new BizException(1003, "条码重复：" + code);
                }
            }
        }
        String mirrorConflict = goodsBarcodeService.findConflict(selfId, data.getBarcode());
        if (mirrorConflict != null) {
            throw new BizException(1003, "条码重复：" + mirrorConflict);
        }
    }

    private List<String> splitBarcode(String barcode) {
        if (barcode == null || barcode.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(barcode.split("[,，]"))
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .toList();
    }

    @Operation(summary = "删除货品")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        long stockCount = stockService.lambdaQuery()
                .eq(StockEntity::getGoodsId, id)
                .gt(StockEntity::getTotal, BigDecimal.ZERO)
                .count();
        if (stockCount > 0) {
            throw new BizException("货品仍有库存，不能删除");
        }
        goodsService.removeById(id);
        goodsBarcodeService.deleteByGoods(id);
        return success();
    }
}
