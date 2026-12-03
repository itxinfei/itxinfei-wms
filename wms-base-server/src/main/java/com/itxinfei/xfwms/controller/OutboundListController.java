package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.OutboundEntity;
import com.itxinfei.xfwms.entity.OutboundListEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.OutboundListService;
import com.itxinfei.xfwms.service.OutboundService;
import com.itxinfei.xfwms.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 出库单明细
 */
@RestController
@RequestMapping("/outboundList")
@Tag(name = "出库单明细")
public class OutboundListController extends BaseController {

    private final OutboundListService outboundListService;
    private final OutboundService outboundService;
    private final GoodsService goodsService;
    private final StockService stockService;

    public OutboundListController(OutboundListService outboundListService, OutboundService outboundService,
                                  GoodsService goodsService, StockService stockService) {
        this.outboundListService = outboundListService;
        this.outboundService = outboundService;
        this.goodsService = goodsService;
        this.stockService = stockService;
    }

    @Operation(summary = "分页查询出库明细")
    @GetMapping("/page")
    public R<Page<OutboundListEntity>> page(@RequestParam Map<String, Object> data) {
        Page<OutboundListEntity> page = getPage();
        IPage<OutboundListEntity> result = outboundListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询出库明细（含货品信息）")
    @GetMapping("/pageDetail")
    public R<Page<OutboundListEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<OutboundListEntity> page = getPage();
        IPage<OutboundListEntity> result = outboundListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询出库明细")
    @GetMapping("/list")
    public R<List<OutboundListEntity>> list(@RequestParam Map<String, Object> data) {
        return success(outboundListService.list(data));
    }

    @Operation(summary = "查询出库明细")
    @GetMapping("/{id}")
    public R<OutboundListEntity> get(@PathVariable Long id) {
        return success(requireFound(outboundListService.getById(id)));
    }

    @Operation(summary = "新增出库明细")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<OutboundListEntity> save(@RequestBody OutboundListEntity data) {
        fillGoods(data);
        if (data.getPickingNum() == null) {
            data.setPickingNum(BigDecimal.ZERO);
        }
        if (data.getDifferenceNum() == null) {
            data.setDifferenceNum(BigDecimal.ZERO);
        }
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        outboundListService.save(data);
        refreshHeader(data.getMasterId());
        return success(data);
    }

    @Operation(summary = "批量新增出库明细")
    @PostMapping("/batch")
    @Transactional(rollbackFor = Exception.class)
    public R<Object> batch(@RequestBody Object body) {
        List<OutboundListEntity> lists;
        if (body instanceof Map<?, ?> map && map.get("stockIds") != null) {
            lists = fromStockIds(map);
        } else {
            lists = parseList(body);
        }
        if (lists.isEmpty()) {
            throw new BizException("明细不能为空");
        }
        for (OutboundListEntity item : lists) {
            fillGoods(item);
            if (item.getPickingNum() == null) {
                item.setPickingNum(BigDecimal.ZERO);
            }
            if (item.getDifferenceNum() == null) {
                item.setDifferenceNum(BigDecimal.ZERO);
            }
            if (item.getStatus() == null) {
                item.setStatus(1);
            }
        }
        outboundListService.saveBatch(lists);
        for (OutboundListEntity item : lists) {
            refreshHeader(item.getMasterId());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", lists.size());
        return success(result);
    }

    @Operation(summary = "修改出库明细")
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> update(@RequestBody OutboundListEntity data) {
        OutboundEntity outbound = outboundService.getById(data.getMasterId());
        if (outbound != null && outbound.getStatus() != 1) {
            throw new BizException("仅新建状态可修改明细");
        }
        fillGoods(data);
        outboundListService.updateById(data);
        refreshHeader(data.getMasterId());
        return success();
    }

    @Operation(summary = "删除出库明细")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        OutboundListEntity item = outboundListService.getById(id);
        outboundListService.removeById(id);
        if (item != null) {
            refreshHeader(item.getMasterId());
        }
        return success();
    }

    @Operation(summary = "查询主单下的出库明细")
    @GetMapping("/masterId")
    public R<List<OutboundListEntity>> getByMaster(@RequestParam Long masterId) {
        return success(outboundListService.lambdaQuery()
                .eq(OutboundListEntity::getMasterId, masterId).list());
    }

    @Operation(summary = "按主单删除明细")
    @DeleteMapping("/masterId")
    public R<Void> deleteByMaster(@RequestParam Long masterId) {
        outboundListService.lambdaUpdate().eq(OutboundListEntity::getMasterId, masterId).remove();
        refreshHeader(masterId);
        return success();
    }

    @Operation(summary = "查询主单下的库位集合")
    @GetMapping("/stockIds")
    public R<List<Long>> stockIds(@RequestParam Map<String, Object> data) {
        Object masterId = data.get("masterId");
        List<Long> ids = new ArrayList<>();
        if (masterId != null) {
            outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, Long.valueOf(String.valueOf(masterId)))
                    .isNotNull(OutboundListEntity::getStockId)
                    .list()
                    .forEach(item -> ids.add(item.getStockId()));
        }
        return success(ids);
    }

    @Operation(summary = "汇总主单数量")
    @GetMapping("/sum/{id}")
    public R<Map<String, Object>> sum(@PathVariable Long id) {
        List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                .eq(OutboundListEntity::getMasterId, id).list();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal picking = BigDecimal.ZERO;
        for (OutboundListEntity item : lists) {
            total = total.add(nvl(item.getOutboundNum()));
            picking = picking.add(nvl(item.getPickingNum()));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("idNum", total);
        result.put("outboundNum", total);
        result.put("pickingNum", picking);
        return success(result);
    }

    private void fillGoods(OutboundListEntity item) {
        if (item.getGoodsId() == null) {
            throw new BizException("货品不能为空");
        }
        GoodsEntity goods = goodsService.getById(item.getGoodsId());
        if (goods == null) {
            throw new BizException("货品不存在：" + item.getGoodsId());
        }
        item.setGoodsCode(goods.getCode());
        item.setGoodsName(goods.getName());
        if (item.getOutboundNum() == null || item.getOutboundNum().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("出库数量必须大于 0");
        }
    }

    @SuppressWarnings("unchecked")
    private List<OutboundListEntity> fromStockIds(Map<?, ?> map) {
        Long masterId = toLong(map.get("masterId"));
        OutboundEntity outbound = masterId == null ? null : outboundService.getById(masterId);
        if (outbound == null) {
            throw new BizException("出库单不存在");
        }
        if (outbound.getStatus() != 1) {
            throw new BizException("仅新建状态可添加明细");
        }
        Object idsObj = map.get("stockIds");
        if (!(idsObj instanceof List<?> ids) || ids.isEmpty()) {
            throw new BizException("请选择要添加的库存");
        }
        List<OutboundListEntity> result = new ArrayList<>();
        for (Object rawId : ids) {
            StockEntity stock = stockService.getById(toLong(rawId));
            if (stock == null || stock.getStatus() == null || stock.getStatus() != 1) {
                throw new BizException("库存不存在或不可用：" + rawId);
            }
            if (outbound.getWarehouseId() != null && !outbound.getWarehouseId().equals(stock.getWarehouseId())) {
                throw new BizException("库存不属于出库单仓库：" + stock.getLocationCode());
            }
            if (outbound.getOwnerId() != null && !outbound.getOwnerId().equals(stock.getOwnerId())) {
                throw new BizException("库存不属于出库单货主：" + stock.getLocationCode());
            }
            if (stock.getFree() == null || stock.getFree().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException("库存可用量为 0：" + stock.getLocationCode());
            }
            OutboundListEntity item = new OutboundListEntity();
            item.setMasterId(masterId);
            item.setGoodsId(stock.getGoodsId());
            item.setGoodsCode(stock.getGoodsCode());
            item.setGoodsName(stock.getGoodsName());
            item.setBatchNo(stock.getBatchNo());
            item.setStockId(stock.getId());
            item.setOutboundNum(stock.getFree());
            item.setPickingNum(BigDecimal.ZERO);
            item.setDifferenceNum(BigDecimal.ZERO);
            item.setStatus(1);
            item.setRemark("按库存行添加");
            result.add(item);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<OutboundListEntity> parseList(Object body) {
        if (body instanceof List<?> list) {
            List<OutboundListEntity> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof OutboundListEntity entity) {
                    result.add(entity);
                }
            }
            return result;
        }
        if (body instanceof Map<?, ?> map) {
            Object lists = map.get("lists") != null ? map.get("lists") : map.get("idList");
            if (lists instanceof List<?> list) {
                List<OutboundListEntity> result = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof OutboundListEntity entity) {
                        result.add(entity);
                    }
                }
                return result;
            }
            OutboundListEntity single = new OutboundListEntity();
            single.setMasterId(toLong(map.get("masterId")));
            single.setGoodsId(toLong(map.get("goodsId")));
            single.setOutboundNum(toDecimal(map.get("outboundNum")));
            single.setRemark(map.get("remark") == null ? null : String.valueOf(map.get("remark")));
            return List.of(single);
        }
        return List.of();
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    private BigDecimal toDecimal(Object value) {
        return value == null ? null : new BigDecimal(String.valueOf(value));
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private void refreshHeader(Long masterId) {
        if (masterId == null) {
            return;
        }
        List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                .eq(OutboundListEntity::getMasterId, masterId).list();
        BigDecimal total = BigDecimal.ZERO;
        for (OutboundListEntity item : lists) {
            total = total.add(nvl(item.getOutboundNum()));
        }
        OutboundEntity update = new OutboundEntity();
        update.setId(masterId);
        update.setGoodsNum(total);
        outboundService.updateById(update);
    }
}
