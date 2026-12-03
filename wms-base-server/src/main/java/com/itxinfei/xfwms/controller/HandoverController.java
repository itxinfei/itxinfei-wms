package com.itxinfei.xfwms.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.dao.HandoverMapper;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 交接任务：交接完成才扣减库存并写流水。
 */
@RestController
@RequestMapping("/handover")
@Tag(name = "交接任务")
public class HandoverController extends BaseController {

    private final HandoverService handoverService;
    private final HandoverGroupService handoverGroupService;
    private final HandoverMapper handoverMapper;
    private final OutboundService outboundService;
    private final OutboundListService outboundListService;
    private final StockService stockService;
    private final StockRecordService stockRecordService;
    private final StockMapper stockMapper;
    private final OutboundTaskMirrorService mirrorService;

    public HandoverController(HandoverService handoverService, HandoverGroupService handoverGroupService,
                              HandoverMapper handoverMapper,
                              OutboundService outboundService,
                              OutboundListService outboundListService, StockService stockService,
                              StockRecordService stockRecordService, StockMapper stockMapper,
                              OutboundTaskMirrorService mirrorService) {
        this.handoverService = handoverService;
        this.handoverGroupService = handoverGroupService;
        this.handoverMapper = handoverMapper;
        this.outboundService = outboundService;
        this.outboundListService = outboundListService;
        this.stockService = stockService;
        this.stockRecordService = stockRecordService;
        this.stockMapper = stockMapper;
        this.mirrorService = mirrorService;
    }

    @Operation(summary = "分页查询交接任务")
    @GetMapping("/page")
    public R<Page<HandoverEntity>> page(@RequestParam Map<String, Object> data) {
        Page<HandoverEntity> page = getPage();
        IPage<HandoverEntity> result = handoverService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询交接任务（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<HandoverEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "不分页查询交接任务")
    @GetMapping("/list")
    public R<List<HandoverEntity>> list(@RequestParam Map<String, Object> data) {
        return success(handoverService.list(data));
    }

    @Operation(summary = "交接任务详情")
    @GetMapping("/{id}")
    public R<HandoverEntity> get(@PathVariable Long id) {
        return success(requireFound(handoverService.getById(id)));
    }

    @Operation(summary = "新增交接任务")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<HandoverEntity> save(@RequestBody HandoverEntity data) {
        if (data.getMasterId() == null) {
            throw new BizException("请选择出库单");
        }
        OutboundEntity outbound = outboundService.getById(data.getMasterId());
        if (outbound == null) {
            throw new BizException("出库单不存在");
        }
        if (outbound.getStatus() != null && outbound.getStatus() == 3) {
            throw new BizException("出库单已取消，不能创建交接任务：" + outbound.getCode());
        }
        if (outbound.getStatus() == null || outbound.getStatus() < 4) {
            throw new BizException("出库单尚未拣货完成，不能创建交接任务：" + outbound.getCode());
        }
        if (outbound.getStatus() >= 6) {
            throw new BizException("出库单已交接完成，不能重复建交接任务：" + outbound.getCode());
        }
        HandoverEntity active = handoverGroupService.activeTaskOf(outbound.getId());
        if (active != null) {
            throw new BizException("该出库单已在交接任务中，不能重复创建：" + active.getCode());
        }
        long exists = handoverService.lambdaQuery()
                .eq(HandoverEntity::getMasterId, data.getMasterId())
                .ne(HandoverEntity::getStatus, 3)
                .count();
        if (exists > 0) {
            throw new BizException("该出库单已有交接任务，不能重复创建：" + outbound.getCode());
        }
        HandoverEntity draft = new HandoverEntity();
        draft.setHandoverName(data.getHandoverName());
        draft.setDriverName(data.getDriverName());
        draft.setDriverPhone(data.getDriverPhone());
        draft.setVehicleNo(data.getVehicleNo());
        draft.setRemark(data.getRemark());
        HandoverEntity task = handoverGroupService.attach(outbound, draft);
        markOutbound(outbound.getId(), 5);
        return success(task);
    }

    @Operation(summary = "修改交接任务")
    @PutMapping
    public R<Void> update(@RequestBody HandoverEntity data) {
        if (data.getId() == null) {
            throw new BizException("请选择交接任务");
        }
        HandoverEntity task = requireFound(handoverService.getById(data.getId()));
        if (task.getStatus() == 2) {
            throw new BizException("交接已完成，不能再修改");
        }
        if (task.getStatus() == 3) {
            throw new BizException("交接任务已取消");
        }
        HandoverEntity update = new HandoverEntity();
        update.setId(task.getId());
        update.setHandoverName(data.getHandoverName());
        update.setDriverName(data.getDriverName());
        update.setDriverPhone(data.getDriverPhone());
        update.setVehicleNo(data.getVehicleNo());
        update.setRemark(data.getRemark());
        handoverService.updateById(update);
        return success();
    }

    @Operation(summary = "删除交接任务")
    @DeleteMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@RequestParam Long id) {
        HandoverEntity task = requireFound(handoverService.getById(id));
        if (task.getStatus() != 0) {
            throw new BizException("仅待分配的交接任务可删除");
        }
        List<Long> outboundIds = handoverGroupService.outboundIds(task);
        for (Long outboundId : outboundIds) {
            OutboundEntity outbound = outboundService.getById(outboundId);
            if (outbound == null) {
                throw new BizException("出库单不存在");
            }
            if (outbound.getStatus() != null && outbound.getStatus() >= 6) {
                throw new BizException(5001, "出库单已交接，不能删除交接任务");
            }
            if (outbound.getStatus() != null && outbound.getStatus() == 5) {
                boolean reverted = outboundService.lambdaUpdate()
                        .eq(OutboundEntity::getId, outboundId)
                        .eq(OutboundEntity::getStatus, 5)
                        .set(OutboundEntity::getStatus, 4)
                        .update();
                if (!reverted) {
                    throw new BizException(5001, "出库单状态已变化，请刷新后重试：" + outbound.getCode());
                }
            }
        }
        handoverGroupService.unlinkAll(id);
        handoverService.removeById(id);
        return success();
    }

    @Operation(summary = "分派交接任务")
    @PutMapping("/distribute")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> distribute(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        HandoverEntity task = handoverService.getById(id);
        if (task == null) {
            throw new BizException("交接任务不存在");
        }
        var update = handoverService.lambdaUpdate()
                .eq(HandoverEntity::getId, id)
                .in(HandoverEntity::getStatus, 0, 1)
                .set(HandoverEntity::getStatus, 1);
        if (data.get("driverName") != null) {
            update.set(HandoverEntity::getDriverName, String.valueOf(data.get("driverName")));
        }
        if (data.get("driverPhone") != null) {
            update.set(HandoverEntity::getDriverPhone, String.valueOf(data.get("driverPhone")));
        }
        if (data.get("handoverName") != null) {
            update.set(HandoverEntity::getHandoverName, String.valueOf(data.get("handoverName")));
        }
        if (data.get("vehicleNo") != null || data.get("license") != null) {
            Object vehicle = data.get("vehicleNo") != null ? data.get("vehicleNo") : data.get("license");
            update.set(HandoverEntity::getVehicleNo, String.valueOf(vehicle).trim());
        }
        if (!update.update()) {
            HandoverEntity latest = handoverService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                throw new BizException("交接任务已完成，不能重新分派");
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("交接任务已取消");
            }
            throw new BizException(5001, "交接任务状态已变化，请刷新后重试");
        }
        for (Long outboundId : handoverGroupService.outboundIds(task)) {
            markOutbound(outboundId, 5);
        }
        return success();
    }

    @Operation(summary = "交接完成：扣减库存并写流水")
    @PutMapping("/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> complete(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        HandoverEntity task = handoverService.getById(id);
        if (task == null) {
            throw new BizException("交接任务不存在");
        }
        if (task.getStatus() == 2) {
            return success();
        }
        List<Long> outboundIds = handoverGroupService.outboundIds(task);
        if (outboundIds.isEmpty()) {
            throw new BizException("交接任务没有关联出库单");
        }
        List<OutboundEntity> outbounds = new ArrayList<>();
        for (Long outboundId : outboundIds) {
            OutboundEntity outbound = outboundService.getById(outboundId);
            if (outbound == null) {
                throw new BizException("出库单不存在");
            }
            if (outbound.getStatus() != null && outbound.getStatus() == 3) {
                throw new BizException("出库单已取消，不能交接：" + outbound.getCode());
            }
            if (outbound.getStatus() != null && outbound.getStatus() >= 6) {
                throw new BizException(5001, "出库单已交接，请刷新后重试：" + outbound.getCode());
            }
            if (outbound.getStatus() == null || outbound.getStatus() < 4) {
                throw new BizException("出库单尚未拣货完成，不能交接：" + outbound.getCode());
            }
            outbounds.add(outbound);
        }
        BigDecimal expectedNum = BigDecimal.ZERO;
        for (OutboundEntity outbound : outbounds) {
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, outbound.getId()).list();
            expectedNum = expectedNum.add(expectedNum(lists));
        }
        BigDecimal actualNum;
        if (data.get("actualNum") != null) {
            actualNum = parseQty(data.get("actualNum"), "实交数量");
        } else if (task.getActualNum() != null) {
            actualNum = task.getActualNum();
        } else {
            actualNum = expectedNum;
        }
        if (actualNum.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("实交数量不能小于 0");
        }
        String mismatchReason = data.get("mismatchReason") != null
                ? String.valueOf(data.get("mismatchReason")).trim()
                : task.getMismatchReason();
        boolean audited = task.getAuditApprover() != null && !task.getAuditApprover().isBlank()
                && task.getAuditTime() != null;
        if (audited && (task.getActualNum() == null || task.getActualNum().compareTo(actualNum) != 0)) {
            throw new BizException("实交数量与复核数量不一致：复核 " + qtyText(task.getActualNum())
                    + "，实交 " + qtyText(actualNum) + "，请重新复核");
        }
        if (!audited && actualNum.compareTo(expectedNum) != 0) {
            throw new BizException("数量不符，需先由具备 handover:audit 权限的人员复核确认：应交 "
                    + qtyText(expectedNum) + "，实交 " + qtyText(actualNum));
        }
        if (actualNum.compareTo(expectedNum) != 0 && (mismatchReason == null || mismatchReason.isBlank())) {
            throw new BizException("数量不符必须填写原因：应交 " + qtyText(expectedNum) + "，实交 " + qtyText(actualNum));
        }
        if (handoverMapper.completeIfRunning(id, LocalDateTime.now()) == 0) {
            HandoverEntity latest = handoverService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("交接任务已取消");
            }
            throw new BizException(5001, "交接任务状态已变化，请刷新后重试");
        }
        for (OutboundEntity outbound : outbounds) {
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, outbound.getId()).list();
            for (OutboundListEntity item : lists) {
                BigDecimal planned = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
                BigDecimal diff = item.getDifferenceNum() == null ? BigDecimal.ZERO : item.getDifferenceNum();
                BigDecimal qty = planned.subtract(diff);
                if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                    if (item.getStockId() != null && planned.compareTo(BigDecimal.ZERO) > 0) {
                        stockMapper.unfreeze(item.getStockId(), planned);
                    }
                    mirrorService.handoverList(id, outbound, item, null, planned, BigDecimal.ZERO);
                    continue;
                }
                if (item.getStockId() == null) {
                    throw new BizException("明细未分配库存，不能交接：" + item.getGoodsName());
                }
                StockEntity stock = stockService.getById(item.getStockId());
                if (stock == null) {
                    throw new BizException("库存记录不存在");
                }
                BigDecimal before = stock.getTotal() == null ? BigDecimal.ZERO : stock.getTotal();
                BigDecimal beforeFree = stock.getFree() == null ? BigDecimal.ZERO : stock.getFree();
                if (stockMapper.deduct(stock.getId(), stock.getLocationId(), qty) == 0) {
                    throw new BizException("库存不足，交接失败：" + item.getGoodsName());
                }
                if (planned.compareTo(qty) > 0) {
                    stockMapper.unfreeze(stock.getId(), planned.subtract(qty));
                }
                StockRecordEntity record = new StockRecordEntity();
                record.setType("OUTBOUND");
                record.setWay("HANDOVER");
                record.setSourceId(outbound.getId());
                record.setCode(outbound.getCode());
                record.setLocationId(stock.getLocationId());
                record.setLocationName(stock.getLocationName());
                record.setGoodsId(stock.getGoodsId());
                record.setGoodsName(stock.getGoodsName());
                record.setBatchNo(stock.getBatchNo());
                record.setOriginal(before);
                record.setOriginalFree(beforeFree);
                record.setAlteration(qty.negate());
                record.setResult(before.subtract(qty));
                record.setResultFree(beforeFree.add(planned.subtract(qty)));
                record.setStatus(1);
                stockRecordService.save(record);
                mirrorService.handoverList(id, outbound, item, stock, planned, qty);
            }
        }
        HandoverEntity update = new HandoverEntity();
        update.setId(id);
        update.setActualNum(actualNum);
        update.setMismatchReason(actualNum.compareTo(expectedNum) == 0 ? "" : mismatchReason);
        if (data.get("vehicleNo") != null) {
            update.setVehicleNo(String.valueOf(data.get("vehicleNo")));
        }
        if (data.get("handoverName") != null) {
            update.setHandoverName(String.valueOf(data.get("handoverName")));
        }
        handoverService.updateById(update);

        for (OutboundEntity outbound : outbounds) {
            boolean completed = outboundService.lambdaUpdate()
                    .eq(OutboundEntity::getId, outbound.getId())
                    .in(OutboundEntity::getStatus, 4, 5)
                    .set(OutboundEntity::getStatus, 6)
                    .update();
            if (!completed) {
                throw new BizException(5001, "出库单状态已变化，请刷新后重试：" + outbound.getCode());
            }
        }
        return success();
    }

    @Operation(summary = "交接前复核：重称重数并登记差异")
    @PutMapping("/audit")
    public R<Void> audit(@RequestBody Map<String, Object> data) {
        StpUtil.checkPermission("handover:audit");
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        HandoverEntity task = handoverService.getById(id);
        if (task == null) {
            throw new BizException("交接任务不存在");
        }
        if (task.getStatus() == 2) {
            throw new BizException("交接已完成，不能再复核");
        }
        if (task.getStatus() == 3) {
            throw new BizException("交接任务已取消");
        }
        if (task.getStatus() != 1) {
            throw new BizException("仅进行中的交接任务可复核");
        }
        BigDecimal actualNum = data.get("actualNum") == null
                ? task.getActualNum()
                : parseQty(data.get("actualNum"), "复核数量");
        if (actualNum == null || actualNum.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("请填写复核数量");
        }
        String reason = data.get("mismatchReason") == null
                ? task.getMismatchReason()
                : String.valueOf(data.get("mismatchReason")).trim();
        BigDecimal expectedNum = expectedNumFor(task);
        if (actualNum.compareTo(expectedNum) != 0 && (reason == null || reason.isBlank())) {
            throw new BizException("数量不符必须填写原因：应交 " + qtyText(expectedNum) + "，实交 " + qtyText(actualNum));
        }
        HandoverEntity update = new HandoverEntity();
        update.setId(id);
        update.setActualNum(actualNum);
        update.setMismatchReason(actualNum.compareTo(expectedNum) == 0 ? "" : (reason == null ? "" : reason));
        update.setAuditApprover(currentAuditor());
        update.setAuditTime(LocalDateTime.now());
        handoverService.updateById(update);
        return success();
    }

    private BigDecimal expectedNumFor(HandoverEntity task) {
        BigDecimal total = BigDecimal.ZERO;
        for (Long outboundId : handoverGroupService.outboundIds(task)) {
            OutboundEntity outbound = outboundService.getById(outboundId);
            if (outbound == null) {
                throw new BizException("出库单不存在");
            }
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, outbound.getId()).list();
            total = total.add(expectedNum(lists));
        }
        return total;
    }

    private BigDecimal expectedNum(List<OutboundListEntity> lists) {
        if (lists == null || lists.isEmpty()) {
            throw new BizException("出库单没有明细");
        }
        BigDecimal expectedNum = BigDecimal.ZERO;
        for (OutboundListEntity item : lists) {
            BigDecimal planned = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
            BigDecimal diff = item.getDifferenceNum() == null ? BigDecimal.ZERO : item.getDifferenceNum();
            BigDecimal actual = planned.subtract(diff);
            if (actual.compareTo(BigDecimal.ZERO) > 0) {
                expectedNum = expectedNum.add(actual);
            }
        }
        return expectedNum;
    }

    private BigDecimal parseQty(Object value, String label) {
        try {
            BigDecimal qty = new BigDecimal(String.valueOf(value).trim()).stripTrailingZeros();
            if (qty.scale() > 3) {
                throw new BizException(label + "最多保留 3 位小数");
            }
            return qty;
        } catch (NumberFormatException e) {
            throw new BizException(label + "格式不正确：" + value);
        }
    }

    private String qtyText(BigDecimal qty) {
        if (qty == null) {
            return "0";
        }
        return qty.stripTrailingZeros().toPlainString();
    }

    private String currentAuditor() {
        try {
            String username = StpUtil.getSession().getString("username");
            if (username != null && !username.isBlank()) {
                return username;
            }
            return "user-" + StpUtil.getLoginIdAsLong();
        } catch (Exception e) {
            throw new BizException("无法识别复核人，请重新登录");
        }
    }

    private void markOutbound(Long masterId, int status) {
        if (masterId == null) {
            return;
        }
        OutboundEntity outbound = outboundService.getById(masterId);
        if (outbound == null) {
            throw new BizException("出库单不存在");
        }
        if (outbound.getStatus() != null && outbound.getStatus() == status) {
            return;
        }
        if (outbound.getStatus() == null || outbound.getStatus() < 4 || outbound.getStatus() >= 6) {
            throw new BizException(5001, "出库单状态已变化，请刷新后重试");
        }
        boolean updated = outboundService.lambdaUpdate()
                .eq(OutboundEntity::getId, masterId)
                .eq(OutboundEntity::getStatus, outbound.getStatus())
                .set(OutboundEntity::getStatus, status)
                .update();
        if (!updated) {
            throw new BizException(5001, "出库单状态已变化，请刷新后重试");
        }
    }
}
