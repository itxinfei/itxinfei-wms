package com.itxinfei.xfwms.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.dao.IncreaseDecreaseMapper;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.entity.*;
import com.itxinfei.xfwms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存损益：审核调整库存、取消、汇总
 */
@RestController
@RequestMapping("/increaseDecrease")
@Tag(name = "库存损益")
public class IncreaseDecreaseController extends BaseController {

    private final IncreaseDecreaseService increaseDecreaseService;
    private final IncreaseDecreaseMapper increaseDecreaseMapper;
    private final StockService stockService;
    private final StockMapper stockMapper;
    private final StockRecordService stockRecordService;

    public IncreaseDecreaseController(IncreaseDecreaseService increaseDecreaseService,
                                      IncreaseDecreaseMapper increaseDecreaseMapper,
                                      StockService stockService,
                                      StockMapper stockMapper,
                                      StockRecordService stockRecordService) {
        this.increaseDecreaseService = increaseDecreaseService;
        this.increaseDecreaseMapper = increaseDecreaseMapper;
        this.stockService = stockService;
        this.stockMapper = stockMapper;
        this.stockRecordService = stockRecordService;
    }

    @Operation(summary = "分页查询损益单")
    @GetMapping("/page")
    public R<Page<IncreaseDecreaseEntity>> page(@RequestParam Map<String, Object> data) {
        Page<IncreaseDecreaseEntity> page = getPage();
        IPage<IncreaseDecreaseEntity> result = increaseDecreaseService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询损益单明细")
    @GetMapping("/pageDetail")
    public R<Page<IncreaseDecreaseEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        return page(data);
    }

    @Operation(summary = "全部损益单")
    @GetMapping("/list")
    public R<List<IncreaseDecreaseEntity>> list(@RequestParam Map<String, Object> data) {
        return success(increaseDecreaseService.list(data));
    }

    @Operation(summary = "损益单详情")
    @GetMapping("/{id}")
    public R<IncreaseDecreaseEntity> get(@PathVariable Long id) {
        return success(requireFound(increaseDecreaseService.getById(id)));
    }

    @Operation(summary = "新增损益单")
    @PostMapping
    public R<IncreaseDecreaseEntity> save(@RequestBody IncreaseDecreaseEntity data) {
        if (data.getStatus() != null && data.getStatus() != 1) {
            throw new BizException("新建损益单状态只能为待审核");
        }
        data.setStatus(1);
        data.setApprover(null);
        data.setApproveTime(null);
        increaseDecreaseService.save(data);
        return success(data);
    }

    @Operation(summary = "修改损益单")
    @PutMapping
    public R<Void> update(@RequestBody IncreaseDecreaseEntity data) {
        IncreaseDecreaseEntity existing = increaseDecreaseService.getById(data.getId());
        if (existing == null) {
            throw new BizException("损益单不存在");
        }
        if (existing.getStatus() == null || existing.getStatus() != 1) {
            throw new BizException("仅待审核损益单可修改");
        }
        if (data.getStatus() != null && data.getStatus() != 1) {
            throw new BizException("不能通过修改接口变更状态，请使用审核或取消");
        }
        data.setStatus(1);
        data.setApprover(null);
        data.setApproveTime(null);
        increaseDecreaseService.updateById(data);
        return success();
    }

    @Operation(summary = "删除损益单")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        IncreaseDecreaseEntity existing = increaseDecreaseService.getById(id);
        if (existing == null) {
            throw new BizException("损益单不存在");
        }
        if (existing.getStatus() == null || existing.getStatus() != 1) {
            throw new BizException("仅待审核损益单可删除");
        }
        increaseDecreaseService.removeById(id);
        return success();
    }

    @Operation(summary = "取消损益单")
    @PutMapping("/cancel")
    public R<Void> cancel(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        IncreaseDecreaseEntity loss = increaseDecreaseService.getById(id);
        if (loss == null) {
            throw new BizException("损益单不存在");
        }
        if (loss.getStatus() == 3) {
            return success();
        }
        if (loss.getStatus() != 1) {
            throw new BizException("仅待审核状态可取消");
        }
        IncreaseDecreaseEntity update = new IncreaseDecreaseEntity();
        update.setId(id);
        update.setStatus(3);
        increaseDecreaseService.updateById(update);
        return success();
    }

    @Operation(summary = "审核通过并调整库存")
    @PutMapping("/change")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> change(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        IncreaseDecreaseEntity loss = increaseDecreaseService.getById(id);
        if (loss == null) {
            throw new BizException("损益单不存在");
        }
        if (loss.getStatus() == 2) {
            return success();
        }
        if (loss.getStatus() == 3) {
            throw new BizException("损益单已取消");
        }
        if (loss.getStatus() != 1) {
            throw new BizException("仅待审核状态可审核");
        }
        StockEntity stock = stockService.getById(loss.getStockId());
        if (stock == null) {
            throw new BizException("损益单关联库存不存在");
        }
        BigDecimal qty = loss.getIdNum() == null ? BigDecimal.ZERO : loss.getIdNum();
        BigDecimal before = stock.getTotal() == null ? BigDecimal.ZERO : stock.getTotal();
        BigDecimal beforeFree = stock.getFree() == null ? BigDecimal.ZERO : stock.getFree();
        String approver = currentApprover();
        LocalDateTime approveTime = LocalDateTime.now();
        if (increaseDecreaseMapper.approveIfPending(id, approver, approveTime) == 0) {
            IncreaseDecreaseEntity latest = increaseDecreaseService.getById(id);
            if (latest != null && latest.getStatus() == 2) {
                return success();
            }
            throw new BizException("损益单状态已变化，请刷新后重试");
        }
        if (stockMapper.adjust(stock.getId(), qty) == 0) {
            throw new BizException("库存已变化或调整后为负，请刷新后重试：" + stock.getGoodsName());
        }
        StockEntity afterStock = stockService.getById(stock.getId());
        BigDecimal after = afterStock == null || afterStock.getTotal() == null
                ? before.add(qty) : afterStock.getTotal();
        BigDecimal afterFree = afterStock == null || afterStock.getFree() == null
                ? beforeFree.add(qty) : afterStock.getFree();
        BigDecimal recordBefore = after.subtract(qty);
        BigDecimal recordBeforeFree = afterFree.subtract(qty);

        StockRecordEntity record = new StockRecordEntity();
        record.setType("ADJUST");
        record.setWay("CHECK");
        record.setSourceId(loss.getId());
        record.setCode(loss.getCode());
        record.setLocationId(stock.getLocationId());
        record.setLocationName(stock.getLocationName());
        record.setGoodsId(stock.getGoodsId());
        record.setGoodsName(stock.getGoodsName());
        record.setBatchNo(stock.getBatchNo());
        record.setOriginal(recordBefore);
        record.setOriginalFree(recordBeforeFree);
        record.setAlteration(qty);
        record.setResult(after);
        record.setResultFree(afterFree);
        record.setStatus(1);
        stockRecordService.save(record);
        return success();
    }

    private String currentApprover() {
        try {
            String username = StpUtil.getSession().getString("username");
            if (username != null && !username.isBlank()) {
                return username;
            }
            return "user-" + StpUtil.getLoginIdAsLong();
        } catch (Exception e) {
            throw new BizException("无法识别审核人，请重新登录");
        }
    }

    @Operation(summary = "损益汇总")
    @GetMapping("/sum")
    public R<Map<String, Object>> sum() {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal money = BigDecimal.ZERO;
        List<IncreaseDecreaseEntity> list = increaseDecreaseService.lambdaQuery()
                .ne(IncreaseDecreaseEntity::getStatus, 3).list();
        for (IncreaseDecreaseEntity item : list) {
            total = total.add(item.getIdNum() == null ? BigDecimal.ZERO : item.getIdNum());
            money = money.add(item.getIdMoney() == null ? BigDecimal.ZERO : item.getIdMoney());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("money", money);
        return success(result);
    }
}
