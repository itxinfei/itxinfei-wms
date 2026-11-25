package com.itxinfei.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.wms.common.base.BaseController;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.R;
import com.itxinfei.wms.common.constants.CodeConstant;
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
    private final OutboundService outboundService;
    private final OutboundListService outboundListService;
    private final HandoverService handoverService;
    private final CodeFactory codeFactory;

    public PickingController(PickingService pickingService, OutboundService outboundService,
                             OutboundListService outboundListService, HandoverService handoverService,
                             CodeFactory codeFactory) {
        this.pickingService = pickingService;
        this.outboundService = outboundService;
        this.outboundListService = outboundListService;
        this.handoverService = handoverService;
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
        return success(pickingService.getById(id));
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
        PickingEntity update = new PickingEntity();
        update.setId(id);
        update.setRealNum(real);
        update.setDifferenceNum(plan.subtract(real));
        update.setStatus(2);
        update.setCompletionTime(LocalDateTime.now());
        pickingService.updateById(update);

        OutboundEntity outbound = outboundService.getById(task.getMasterId());
        if (outbound != null) {
            List<OutboundListEntity> lists = outboundListService.lambdaQuery()
                    .eq(OutboundListEntity::getMasterId, outbound.getId()).list();
            BigDecimal totalPlan = BigDecimal.ZERO;
            for (OutboundListEntity item : lists) {
                totalPlan = totalPlan.add(item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum());
            }
            for (OutboundListEntity item : lists) {
                BigDecimal picked = item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum();
                if (totalPlan.compareTo(BigDecimal.ZERO) > 0) {
                    picked = picked.multiply(real).divide(totalPlan, 3, java.math.RoundingMode.DOWN);
                }
                OutboundListEntity listUpdate = new OutboundListEntity();
                listUpdate.setId(item.getId());
                listUpdate.setPickingNum(picked);
                listUpdate.setDifferenceNum((item.getOutboundNum() == null ? BigDecimal.ZERO : item.getOutboundNum()).subtract(picked));
                outboundListService.updateById(listUpdate);
            }

            long unfinished = pickingService.lambdaQuery()
                    .eq(PickingEntity::getMasterId, outbound.getId())
                    .ne(PickingEntity::getStatus, 2)
                    .ne(PickingEntity::getStatus, 3)
                    .count();
            if (unfinished == 0) {
                OutboundEntity outboundUpdate = new OutboundEntity();
                outboundUpdate.setId(outbound.getId());
                outboundUpdate.setStatus(4);
                outboundService.updateById(outboundUpdate);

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
                }
            }
        }
        return success();
    }
}
