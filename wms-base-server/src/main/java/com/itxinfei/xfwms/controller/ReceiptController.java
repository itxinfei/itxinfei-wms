package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.NotFoundException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.GroundingEntity;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import com.itxinfei.xfwms.entity.ReceivingEntity;
import com.itxinfei.xfwms.entity.dto.ReceiptSaveDTO;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.GroundingService;
import com.itxinfei.xfwms.service.ReceiptListService;
import com.itxinfei.xfwms.service.ReceiptService;
import com.itxinfei.xfwms.service.ReceivingService;
import com.itxinfei.xfwms.service.DocumentStageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 入库单
 */
@Slf4j
@RestController
@RequestMapping("/receipt")
@Tag(name = "入库单")
public class ReceiptController extends BaseController {

    private final ReceiptService receiptService;
    private final ReceiptListService receiptListService;
    private final ReceivingService receivingService;
    private final GroundingService groundingService;
    private final GoodsService goodsService;
    private final com.itxinfei.xfwms.factory.CodeFactory codeFactory;
    private final DocumentStageService documentStageService;

    public ReceiptController(ReceiptService receiptService,
                             ReceiptListService receiptListService,
                             ReceivingService receivingService,
                             GroundingService groundingService,
                             GoodsService goodsService,
                             com.itxinfei.xfwms.factory.CodeFactory codeFactory,
                             DocumentStageService documentStageService) {
        this.receiptService = receiptService;
        this.receiptListService = receiptListService;
        this.receivingService = receivingService;
        this.groundingService = groundingService;
        this.goodsService = goodsService;
        this.codeFactory = codeFactory;
        this.documentStageService = documentStageService;
    }

    @Operation(summary = "分页查询入库单")
    @GetMapping("/page")
    public R<IPage<ReceiptEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ReceiptEntity> page = getPage();
        IPage<ReceiptEntity> result = receiptService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询入库单（含明细）")
    @GetMapping("/pageDetail")
    public R<Page<ReceiptEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<ReceiptEntity> page = getPage();
        IPage<ReceiptEntity> result = receiptService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "入库单阶段数量摘要")
    @GetMapping("/status")
    public R<Map<String, Long>> status(@RequestParam(required = false) Long warehouseId,
                                       @RequestParam(required = false) Long ownerId,
                                       @RequestParam(required = false) String code,
                                       @RequestParam(required = false) String type) {
        return success(documentStageService.receiptStatus(warehouseId, ownerId, code, type));
    }

    @Operation(summary = "不分页查询入库单")
    @GetMapping("/list")
    public R<List<ReceiptEntity>> list(@RequestParam Map<String, Object> data) {
        return success(receiptService.list(data));
    }

    @Operation(summary = "入库单详情（含明细）")
    @GetMapping("/detail/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        ReceiptEntity header = receiptService.getById(id);
        if (header == null) {
            throw new NotFoundException("入库单不存在");
        }
        List<ReceiptListEntity> lists = receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getMasterId, id).list();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("header", header);
        result.put("lists", lists);
        result.put("idList", lists);
        result.put("stages", buildStages(header));
        return success(result);
    }

    @Operation(summary = "入库单详情")
    @GetMapping("/{id}")
    public R<ReceiptEntity> get(@PathVariable Long id) {
        return success(requireFound(receiptService.getById(id)));
    }

    @Operation(summary = "新增入库单")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<ReceiptEntity> save(@RequestBody @Validated(Save.class) ReceiptSaveDTO data) {
        if (data.getCode() == null || data.getCode().isBlank()) {
            data.setCode(codeFactory.nextCode(com.itxinfei.xfwms.common.constants.CodeConstant.RECEIPT));
        }
        data.setStatus(1);
        data.setReceivedNum(0);
        receiptService.save(data);
        saveDetails(data);
        return success(data);
    }

    @Operation(summary = "修改入库单")
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> update(@RequestBody @Validated(Update.class) ReceiptSaveDTO data) {
        ReceiptEntity receipt = receiptService.getById(data.getId());
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        if (receipt.getStatus() != 1) {
            throw new BizException("仅新建状态可修改");
        }
        receiptService.updateById(data);
        if (data.getLists() != null) {
            receiptListService.lambdaUpdate().eq(ReceiptListEntity::getMasterId, data.getId()).remove();
            saveDetails(data);
        }
        return success();
    }

    @Operation(summary = "删除入库单")
    @DeleteMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@RequestParam Long id) {
        ReceiptEntity receipt = receiptService.getById(id);
        if (receipt == null) {
            return success();
        }
        if (receipt.getStatus() != 1 && receipt.getStatus() != 3) {
            throw new BizException("已产生作业实绩的入库单不能删除");
        }
        receiptListService.lambdaUpdate().eq(ReceiptListEntity::getMasterId, id).remove();
        receiptService.removeById(id);
        return success();
    }

    @Operation(summary = "提交入库单（生成收货任务）")
    @PostMapping("/submit")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> submit(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        ReceiptEntity receipt = receiptService.getById(id);
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        if (receipt.getStatus() == 2) {
            return success();
        }
        if (receipt.getStatus() == 3) {
            throw new BizException("入库单已取消，不能提交");
        }
        if (receipt.getStatus() != 1) {
            throw new BizException("仅新建状态可提交");
        }
        boolean claimed = receiptService.lambdaUpdate()
                .eq(ReceiptEntity::getId, id)
                .eq(ReceiptEntity::getStatus, 1)
                .set(ReceiptEntity::getStatus, 2)
                .update();
        if (!claimed) {
            ReceiptEntity latest = receiptService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            throw new BizException(5001, "入库单状态已变化，请刷新后重试");
        }
        long active = receivingService.lambdaQuery()
                .eq(ReceivingEntity::getReceiptId, id)
                .ne(ReceivingEntity::getStatus, 3)
                .count();
        if (active == 0) {
            List<ReceiptListEntity> details = receiptListService.lambdaQuery()
                    .eq(ReceiptListEntity::getMasterId, id)
                    .list();
            if (details.isEmpty()) {
                ReceivingEntity task = new ReceivingEntity();
                task.setCode(receipt.getCode() + "-R1");
                task.setReceiptId(id);
                task.setWarehouseId(receipt.getWarehouseId());
                task.setOwnerId(receipt.getOwnerId());
                task.setPlanNum(receipt.getPlanNum());
                task.setReceivedNum(0);
                task.setStatus(0);
                receivingService.save(task);
            } else {
                // 按库区 + 货主 + 作业组拆分收货任务；未指定时归入同一默认任务。
                Map<String, List<ReceiptListEntity>> groups = new LinkedHashMap<>();
                for (ReceiptListEntity detail : details) {
                    Long areaId = detail.getAreaId();
                    Long ownerId = detail.getOwnerId() == null ? receipt.getOwnerId() : detail.getOwnerId();
                    String workGroup = detail.getWorkGroup() == null ? "" : detail.getWorkGroup().trim();
                    String key = (areaId == null ? "" : areaId) + "|" + (ownerId == null ? "" : ownerId) + "|" + workGroup;
                    groups.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(detail);
                }
                int seq = 0;
                for (Map.Entry<String, List<ReceiptListEntity>> group : groups.entrySet()) {
                    List<ReceiptListEntity> rows = group.getValue();
                    ReceiptListEntity first = rows.get(0);
                    int planNum = rows.stream()
                            .mapToInt(row -> row.getPlanNum() == null ? 0 : row.getPlanNum())
                            .sum();
                    ReceivingEntity task = new ReceivingEntity();
                    task.setCode(receipt.getCode() + "-R" + (++seq));
                    task.setReceiptId(id);
                    task.setWarehouseId(receipt.getWarehouseId());
                    task.setAreaId(first.getAreaId());
                    task.setOwnerId(first.getOwnerId() == null ? receipt.getOwnerId() : first.getOwnerId());
                    task.setWorkGroup(first.getWorkGroup());
                    task.setPlanNum(planNum);
                    task.setReceivedNum(0);
                    task.setStatus(0);
                    receivingService.save(task);
                    receiptListService.lambdaUpdate()
                            .in(ReceiptListEntity::getId, rows.stream().map(ReceiptListEntity::getId).toList())
                            .set(ReceiptListEntity::getReceivingId, task.getId())
                            .update();
                }
            }
        }
        return success();
    }

    @Operation(summary = "取消入库单")
    @PostMapping("/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        ReceiptEntity receipt = receiptService.getById(id);
        if (receipt == null) {
            throw new BizException("入库单不存在");
        }
        if (receipt.getStatus() != 1 && receipt.getStatus() != 2) {
            throw new BizException("已开始上架或已完成的入库单不能取消");
        }
        if (receipt.getStatus() == 2) {
            long received = receiptListService.lambdaQuery()
                    .eq(ReceiptListEntity::getMasterId, id)
                    .gt(ReceiptListEntity::getReceivedNum, 0)
                    .count();
            if (received > 0) {
                throw new BizException(2021, "已产生收货实绩，不能取消入库单");
            }
        }
        ReceiptEntity update = new ReceiptEntity();
        update.setId(id);
        update.setStatus(3);
        update.setCancelReason(data.get("reason") == null ? "手工取消" : String.valueOf(data.get("reason")));
        update.setCancelTime(LocalDateTime.now());
        receiptService.updateById(update);

        receivingService.lambdaUpdate()
                .eq(ReceivingEntity::getReceiptId, id)
                .ne(ReceivingEntity::getStatus, 2)
                .set(ReceivingEntity::getStatus, 3)
                .update();
        groundingService.lambdaUpdate()
                .eq(GroundingEntity::getReceiptId, id)
                .ne(GroundingEntity::getStatus, 2)
                .set(GroundingEntity::getStatus, 3)
                .update();
        return success();
    }

    @Operation(summary = "生成收货任务（手工重试）")
    @PostMapping("/receiving")
    public R<Void> receiving(@RequestBody Map<String, Object> data) {
        return submit(data);
    }

    private List<Map<String, Object>> buildStages(ReceiptEntity header) {
        List<ReceivingEntity> receivingTasks = receivingService.lambdaQuery()
                .eq(ReceivingEntity::getReceiptId, header.getId())
                .list();
        List<GroundingEntity> groundingTasks = groundingService.lambdaQuery()
                .eq(GroundingEntity::getReceiptId, header.getId())
                .list();
        LocalDateTime receiveStart = null;
        LocalDateTime receiveEnd = null;
        for (ReceivingEntity task : receivingTasks) {
            LocalDateTime start = task.getStartTime() == null ? task.getCreateTime() : task.getStartTime();
            if (start != null && (receiveStart == null || start.isBefore(receiveStart))) {
                receiveStart = start;
            }
            if (task.getEndTime() != null && (receiveEnd == null || task.getEndTime().isAfter(receiveEnd))) {
                receiveEnd = task.getEndTime();
            }
        }
        LocalDateTime groundStart = null;
        LocalDateTime groundEnd = null;
        for (GroundingEntity task : groundingTasks) {
            LocalDateTime start = task.getStartTime() == null ? task.getCreateTime() : task.getStartTime();
            if (start != null && (groundStart == null || start.isBefore(groundStart))) {
                groundStart = start;
            }
            if (task.getEndTime() != null && (groundEnd == null || task.getEndTime().isAfter(groundEnd))) {
                groundEnd = task.getEndTime();
            }
        }
        return List.of(
                stage("新建", header.getCreateTime()),
                stage("收货中", receiveStart),
                stage("收货完成", receiveEnd),
                stage("上架中", groundStart),
                stage("上架完成", groundEnd)
        );
    }

    private Map<String, Object> stage(String label, LocalDateTime time) {
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("label", label);
        stage.put("time", time);
        return stage;
    }

    private void saveDetails(ReceiptSaveDTO data) {
        List<ReceiptListEntity> lists = data.getLists();
        if (lists == null || lists.isEmpty()) {
            throw new BizException("入库单至少一行明细");
        }
        int planTotal = 0;
        for (ReceiptListEntity item : lists) {
            if (item.getGoodsId() == null) {
                throw new BizException("明细行货品不能为空");
            }
            if (item.getPlanNum() == null || item.getPlanNum() <= 0) {
                throw new BizException("明细行计划数量必须大于 0");
            }
            GoodsEntity goods = goodsService.getById(item.getGoodsId());
            if (goods == null) {
                throw new BizException("货品不存在：" + item.getGoodsId());
            }
            item.setGoodsCode(goods.getCode());
            item.setGoodsName(goods.getName());
            item.setMasterId(data.getId());
            item.setReceivedNum(item.getReceivedNum() == null ? 0 : item.getReceivedNum());
            planTotal += item.getPlanNum();
        }
        receiptListService.saveBatch(lists);
        data.setPlanNum(planTotal);
        receiptService.lambdaUpdate()
                .eq(ReceiptEntity::getId, data.getId())
                .set(ReceiptEntity::getPlanNum, planTotal)
                .update();
    }
}
