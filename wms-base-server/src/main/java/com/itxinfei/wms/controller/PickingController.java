package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.common.constants.CodeConstant;
import com.itxinfei.wms.dao.PickingMapper;
import com.itxinfei.wms.entity.*;
import com.itxinfei.wms.factory.CodeFactory;
import com.itxinfei.wms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 拣货任务
 */
@RestController
@RequestMapping("/picking")
@Tag(name = "拣货任务")
public class PickingController extends BaseController {

    private final PickingService pickingService;
    private final PickingMapper pickingMapper;
    private final OutboundService outboundService;
    private final OutboundListService outboundListService;
    private final HandoverService handoverService;
    private final ShortageService shortageService;
    private final CodeFactory codeFactory;

    private Map<Long, BigDecimal> parseRowQtys(Object rows, BigDecimal real) {
        Map<Long, BigDecimal> result = new java.util.HashMap<>();
        if (!(rows instanceof List<?> list) || list.isEmpty()) {
            return result;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> row)) {
                throw new BizException("拣货行格式错误");
            }
            Object listId = row.get("listId") == null ? row.get("id") : row.get("listId");
            Object qtyValue = row.get("realNum") == null ? row.get("num") : row.get("realNum");
            if (listId == null || qtyValue == null) {
                throw new BizException("拣货行必须包含 listId/realNum");
            }
            BigDecimal qty = new BigDecimal(String.valueOf(qtyValue));
            if (qty.compareTo(BigDecimal.ZERO) < 0) {
                throw new BizException("实拣数量不能小于 0");
            }
            result.put(Long.valueOf(String.valueOf(listId)), qty);
            sum = sum.add(qty);
        }
        if (sum.compareTo(real) != 0) {
            throw new BizException("行实拣合计 " + sum.stripTrailingZeros().toPlainString()
                    + " 与总实拣 " + real.stripTrailingZeros().toPlainString() + " 不一致");
        }
        return result;
    }

    public PickingController(PickingService pickingService, PickingMapper pickingMapper,
                             OutboundService outboundService,
                             OutboundListService outboundListService, HandoverService handoverService,
                             ShortageService shortageService, CodeFactory codeFactory) {
        this.pickingService = pickingService;
        this.pickingMapper = pickingMapper;
        this.outboundService = outboundService;
        this.outboundListService = outboundListService;
        this.handoverService = handoverService;
        this.shortageService = shortageService;
        this.codeFactory = codeFactory;
    }

    @Operation(summary = "分页查询拣货任务")
    @GetMapping("/page")
    public R<Page<PickingEntity>> page(@RequestParam Map<String, Object> data) {
        Page<PickingEntity> page = getPage();
        IPage<PickingEntity> result = pickingService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询拣货任务（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<PickingEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "不分页查询拣货任务")
    @GetMapping("/list")
    public R<List<PickingEntity>> list(@RequestParam Map<String, Object> data) {
        return success(pickingService.list(data));
    }

    @Operation(summary = "拣货任务详情")
    @GetMapping("/{id}")
    public R<PickingEntity> get(@PathVariable Long id) {
        return success(requireFound(pickingService.getById(id)));
    }

    @Operation(summary = "新增拣货任务")
    @PostMapping
    public R<PickingEntity> save(@RequestBody PickingEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(0);
        }
        pickingService.save(data);
        return success(data);
    }

    @Operation(summary = "修改拣货任务")
    @PutMapping
    public R<Void> update(@RequestBody PickingEntity data) {
        pickingService.updateById(data);
        return success();
    }

    @Operation(summary = "删除拣货任务")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        pickingService.removeById(id);
        return success();
    }

    @Operation(summary = "分派拣货任务")
    @PutMapping("/distribute")
    public R<Void> distribute(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        PickingEntity task = pickingService.getById(id);
        if (task == null) {
            throw new BizException("拣货任务不存在");
        }
        if (task.getStatus() != 0 && task.getStatus() != 1) {
            throw new BizException("任务已完成或已取消");
        }
        PickingEntity update = new PickingEntity();
        update.setId(id);
        update.setStatus(1);
        if (data.get("personName") != null) {
            update.setPersonName(String.valueOf(data.get("personName")));
        }
        if (data.get("areaId") != null) {
            update.setAreaId(Long.valueOf(String.valueOf(data.get("areaId"))));
        }
        pickingService.updateById(update);
        return success();
    }

    @Operation(summary = "拣货完成")
    @PutMapping("/complete")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> complete(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        PickingEntity task = pickingService.getById(id);
        if (task == null) {
            throw new BizException("拣货任务不存在");
        }
        if (task.getStatus() == 2) {
            return success();
        }
        BigDecimal plan = task.getPickingNum() == null ? BigDecimal.ZERO : task.getPickingNum();
        BigDecimal real = data.get("realNum") == null ? plan : new BigDecimal(String.valueOf(data.get("realNum")));
        if (real.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("实拣数量不能小于 0");
        }
        if (real.compareTo(plan) > 0) {
            throw new BizException("实拣数量不能超过分配数量");
        }
        if (pickingMapper.completeIfRunning(id, real, plan.subtract(real), LocalDateTime.now()) == 0) {
            PickingEntity latest = pickingService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            if (latest != null && latest.getStatus() == 3) {
                throw new BizException("拣货任务已取消");
            }
            throw new BizException(5001, "拣货任务状态已变化，请刷新后重试");
        }

        OutboundEntity outbound = outboundService.getById(task.getMasterId());
        if (outbound != null) {
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, outbound.getId()).list();
            Map<Long, BigDecimal> rowQtys = parseRowQtys(data.get("rows"), real);
            BigDecimal totalPlan = BigDecimal.ZERO;
            for (OutboundListEntity item : lists) {
                totalPlan = totalPlan.add(item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum());
            }
            Map<Long, BigDecimal> pickedByList = new java.util.HashMap<>();
            for (OutboundListEntity item : lists) {
                BigDecimal planned = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
                BigDecimal picked;
                if (!rowQtys.isEmpty()) {
                    picked = rowQtys.getOrDefault(item.getId(), BigDecimal.ZERO);
                    if (picked.compareTo(planned) > 0) {
                        throw new BizException("行实拣数量不能超过应拣：" + item.getGoodsName());
                    }
                } else {
                    picked = planned;
                    if (totalPlan.compareTo(BigDecimal.ZERO) > 0) {
                        picked = picked.multiply(real).divide(totalPlan, 3, java.math.RoundingMode.DOWN);
                    }
                }
                pickedByList.put(item.getId(), picked);
                OutboundListEntity listUpdate = new OutboundListEntity();
                listUpdate.setId(item.getId());
                listUpdate.setPickingNum(picked);
                listUpdate.setDifferenceNum(planned.subtract(picked));
                outboundListService.updateById(listUpdate);
            }

            long unfinished = pickingService.lambdaQuery()
                    .eq(PickingEntity::getMasterId, outbound.getId())
                    .ne(PickingEntity::getStatus, 2)
                    .ne(PickingEntity::getStatus, 3)
                    .count();
            if (unfinished == 0) {
                boolean completed = outboundService.lambdaUpdate()
                        .eq(OutboundEntity::getId, outbound.getId())
                        .eq(OutboundEntity::getStatus, 2)
                        .set(OutboundEntity::getStatus, 4)
                        .update();
                if (!completed) {
                    OutboundEntity latest = outboundService.getById(outbound.getId());
                    if (latest != null && latest.getStatus() == 3) {
                        throw new BizException("出库单已取消，不能完成拣货");
                    }
                    throw new BizException(5001, "出库单状态已变化，请刷新后重试");
                }

                // 同一货品可能被拆到多个库位/批次，缺货记录按货品汇总，避免唯一键冲突
                Map<Long, ShortageEntity> shortages = new java.util.LinkedHashMap<>();
                for (OutboundListEntity item : lists) {
                    BigDecimal planned = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
                    BigDecimal picked = pickedByList.getOrDefault(item.getId(), BigDecimal.ZERO);
                    ShortageEntity record = shortages.computeIfAbsent(item.getGoodsId(), k -> {
                        ShortageEntity row = new ShortageEntity();
                        row.setMasterId(outbound.getId());
                        row.setOutboundCode(outbound.getCode());
                        row.setWarehouseId(outbound.getWarehouseId());
                        row.setOwnerId(outbound.getOwnerId());
                        row.setGoodsId(item.getGoodsId());
                        row.setGoodsCode(item.getGoodsCode());
                        row.setGoodsName(item.getGoodsName());
                        row.setPlanNum(BigDecimal.ZERO);
                        row.setPickedNum(BigDecimal.ZERO);
                        row.setShortageNum(BigDecimal.ZERO);
                        row.setStatus(0);
                        row.setRemark("拣货差异自动生成");
                        return row;
                    });
                    record.setPlanNum(record.getPlanNum().add(planned));
                    record.setPickedNum(record.getPickedNum().add(picked));
                }
                for (ShortageEntity record : shortages.values()) {
                    BigDecimal shortage = record.getPlanNum().subtract(record.getPickedNum());
                    if (shortage.compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    record.setShortageNum(shortage);
                    shortageService.save(record);
                }

                long handovers = handoverService.lambdaQuery()
                        .eq(HandoverEntity::getMasterId, outbound.getId())
                        .ne(HandoverEntity::getStatus, 3)
                        .count();
                if (handovers == 0) {
                    HandoverEntity handover = new HandoverEntity();
                    handover.setCode(codeFactory.nextCode(CodeConstant.HANDOVER));
                    handover.setMasterId(outbound.getId());
                    handover.setOutboundCode(outbound.getCode());
                    handover.setCarrierId(outbound.getCarrierId());
                    handover.setCarrierName(outbound.getCarrierName());
                    handover.setStatus(0);
                    handoverService.save(handover);
                    outboundService.lambdaUpdate()
                            .eq(OutboundEntity::getId, outbound.getId())
                            .eq(OutboundEntity::getStatus, 4)
                            .set(OutboundEntity::getStatus, 5)
                            .update();
                }
            }
        }
        return success();
    }
}
