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

    @Operation(summary = "新增入库单明细")
    @PostMapping
    public R<ReceiptListEntity> save(@RequestBody ReceiptListEntity data) {
        receiptListService.save(data);
        return success(data);
    }

    @Operation(summary = "修改入库单明细")
    @PutMapping
    public R<Void> update(@RequestBody ReceiptListEntity data) {
        receiptListService.updateById(data);
        return success();
    }

    @Operation(summary = "删除入库单明细")
    @DeleteMapping
    public R<Void> delete(@RequestParam Map<String, Object> data) {
        Object ids = data.get("ids") != null ? data.get("ids") : data.get("id");
        if (ids == null) {
            return success();
        }
        if (ids instanceof List<?> list) {
            List<Long> idList = list.stream().map(item -> Long.valueOf(String.valueOf(item))).toList();
            receiptListService.removeByIds(idList);
        } else {
            receiptListService.removeById(Long.valueOf(String.valueOf(ids)));
        }
        return success();
    }

    @Operation(summary = "全部入库单明细")
    @GetMapping("/list")
    public R<List<ReceiptListEntity>> list(@RequestParam Map<String, Object> data) {
        return success(receiptListService.list(data));
    }

    @Operation(summary = "入库单明细详情")
    @GetMapping("/{id}")
    public R<ReceiptListEntity> get(@PathVariable Long id) {
        return success(receiptListService.getById(id));
    }

    @Operation(summary = "按主单汇总")
    @GetMapping("/sum/{masterId}")
    public R<Map<String, Object>> sum(@PathVariable Long masterId) {
        List<ReceiptListEntity> lists = receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getMasterId, masterId).list();
        int planNum = 0;
        int receivedNum = 0;
        for (ReceiptListEntity item : lists) {
            planNum += item.getPlanNum() == null ? 0 : item.getPlanNum();
            receivedNum += item.getReceivedNum() == null ? 0 : item.getReceivedNum();
        }
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("planNum", planNum);
        result.put("receivedNum", receivedNum);
        return success(result);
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
