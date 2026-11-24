package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.entity.ReceiptListEntity;
import com.itxinfei.wms.service.ReceiptListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 入库单明细
 */
@Slf4j
@RestController
@RequestMapping("/receiptList")
@Tag(name = "入库单明细")
public class ReceiptListController extends BaseController {

    private final ReceiptListService receiptListService;

    public ReceiptListController(ReceiptListService receiptListService) {
        this.receiptListService = receiptListService;
    }

    @Operation(summary = "分页查询入库单明细")
    @GetMapping("/page")
    public R<IPage<ReceiptListEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ReceiptListEntity> page = getPage();
        IPage<ReceiptListEntity> result = receiptListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询入库单明细（按主单）")
    @GetMapping("/pageDetail")
    public R<Page<ReceiptListEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<ReceiptListEntity> page = getPage();
        IPage<ReceiptListEntity> result = receiptListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "按主单查询明细")
    @GetMapping("/masterId")
    public R<List<ReceiptListEntity>> masterId(@RequestParam Long masterId) {
        return success(receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getMasterId, masterId)
                .orderByAsc(ReceiptListEntity::getId)
                .list());
    }

    @Operation(summary = "按货品查询已入库明细")
    @GetMapping("/goodsIds")
    public R<List<ReceiptListEntity>> goodsIds(@RequestParam List<Long> goodsIds) {
        return success(receiptListService.lambdaQuery()
                .in(ReceiptListEntity::getGoodsId, goodsIds)
                .list());
    }

    @Operation(summary = "批量保存明细")
    @PostMapping("/batch")
    public R<Void> batch(@RequestBody List<ReceiptListEntity> lists) {
        if (lists == null || lists.isEmpty()) {
            throw new BizException("明细不能为空");
        }
        receiptListService.saveBatch(lists);
        return success();
    }
}
