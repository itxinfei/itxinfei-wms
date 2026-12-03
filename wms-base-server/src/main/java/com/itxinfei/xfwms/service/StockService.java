package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.StockMapper;
import com.itxinfei.xfwms.entity.StockEntity;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class StockService extends CrudServiceImpl<StockMapper, StockEntity> {

    private final LocationLockService locationLockService;
    private final StockRecordService stockRecordService;

    public StockService(LocationLockService locationLockService, StockRecordService stockRecordService) {
        this.locationLockService = locationLockService;
        this.stockRecordService = stockRecordService;
    }

    @Override
    public boolean save(StockEntity entity) {
        locationLockService.assertLocationWritable(entity.getLocationId(), "新增库存");
        return super.save(entity);
    }

    @Override
    public boolean updateById(StockEntity entity) {
        Long locationId = entity.getLocationId();
        if (locationId == null && entity.getId() != null) {
            StockEntity current = getById(entity.getId());
            if (current != null) {
                locationId = current.getLocationId();
            }
        }
        locationLockService.assertLocationWritable(locationId, "修改库存");
        return super.updateById(entity);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> freezeManual(Long stockId, BigDecimal qty, String reason) {
        StockEntity before = requireStock(stockId);
        BigDecimal freezeQty = positiveQty(qty);
        String freezeReason = requireReason(reason);
        if (before.getStatus() == null || before.getStatus() != 1) {
            throw new BizException("当前库存不是可用状态，不能人工冻结");
        }
        BigDecimal free = zeroIfNull(before.getFree());
        if (free.compareTo(freezeQty) < 0) {
            throw new BizException("可用库存不足：当前可用 " + plain(free) + "，本次冻结 " + plain(freezeQty));
        }
        locationLockService.assertLocationWritable(before.getLocationId(), "人工冻结库存");
        int updated = baseMapper.freezeManual(before.getId(), before.getLocationId(), freezeQty);
        if (updated == 0) {
            throw new BizException("库存已变化，冻结失败，请刷新后重试");
        }
        StockEntity after = requireStock(stockId);
        saveRecord("FREEZE", before, after, freezeQty, "人工冻结 " + plain(freezeQty) + "；原因：" + freezeReason);
        return result(after, freezeReason);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> unfreezeManual(Long stockId, BigDecimal qty, String reason) {
        StockEntity before = requireStock(stockId);
        BigDecimal unfreezeQty = positiveQty(qty);
        String unfreezeReason = requireReason(reason);
        if (before.getStatus() == null || before.getStatus() != 1) {
            throw new BizException("当前库存不是可用状态，不能人工解冻");
        }
        BigDecimal manualFrozen = zeroIfNull(before.getManualFrozen());
        if (manualFrozen.compareTo(unfreezeQty) < 0) {
            throw new BizException("人工冻结量不足：当前可解冻 " + plain(manualFrozen) + "，本次解冻 " + plain(unfreezeQty));
        }
        locationLockService.assertLocationWritable(before.getLocationId(), "人工解冻库存");
        int updated = baseMapper.unfreezeManual(before.getId(), before.getLocationId(), unfreezeQty);
        if (updated == 0) {
            throw new BizException("库存已变化，解冻失败，请刷新后重试");
        }
        StockEntity after = requireStock(stockId);
        saveRecord("UNFREEZE", before, after, unfreezeQty, "人工解冻 " + plain(unfreezeQty) + "；原因：" + unfreezeReason);
        return result(after, unfreezeReason);
    }

    private StockEntity requireStock(Long stockId) {
        if (stockId == null) {
            throw new BizException("库存ID不能为空");
        }
        StockEntity stock = getById(stockId);
        if (stock == null) {
            throw new BizException("库存不存在或已删除");
        }
        return stock;
    }

    private void saveRecord(String type, StockEntity before, StockEntity after, BigDecimal qty, String remark) {
        StockRecordEntity record = new StockRecordEntity();
        record.setType(type);
        record.setWay("MANUAL");
        record.setSourceId(before.getId());
        record.setCode("FREEZE".equals(type) ? "人工冻结" : "人工解冻");
        record.setLocationId(before.getLocationId());
        record.setLocationName(before.getLocationName());
        record.setGoodsId(before.getGoodsId());
        record.setGoodsName(before.getGoodsName());
        record.setBatchNo(before.getBatchNo());
        record.setOriginal(zeroIfNull(before.getTotal()));
        record.setOriginalFree(zeroIfNull(before.getFree()));
        record.setAlteration(BigDecimal.ZERO);
        record.setResult(zeroIfNull(after.getTotal()));
        record.setResultFree(zeroIfNull(after.getFree()));
        record.setStatus(1);
        record.setRemark(remark);
        stockRecordService.save(record);
    }

    private Map<String, Object> result(StockEntity stock, String reason) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stockId", stock.getId());
        result.put("total", stock.getTotal());
        result.put("frozen", stock.getFrozen());
        result.put("manualFrozen", stock.getManualFrozen());
        result.put("free", stock.getFree());
        result.put("reason", reason);
        return result;
    }

    private BigDecimal positiveQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("数量必须大于 0");
        }
        return qty.stripTrailingZeros();
    }

    private String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BizException("请填写冻结或解冻原因");
        }
        String value = reason.trim();
        if (value.length() > 200) {
            throw new BizException("原因不能超过 200 字");
        }
        return value;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
