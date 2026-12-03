package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 货品条码镜像表。主表 wms_goods.barcode 仍保留逗号串兼容老查询，
 * wms_goods_barcode 作为一品多码的规范索引，保存时同步。
 */
@Slf4j
@Service
public class GoodsBarcodeService {

    private final JdbcTemplate jdbcTemplate;

    public GoodsBarcodeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void sync(Long goodsId, String barcode) {
        if (goodsId == null) {
            return;
        }
        long tenantId = TenantContext.require();
        jdbcTemplate.update("DELETE FROM wms_goods_barcode WHERE tenant_id=? AND goods_id=?", tenantId, goodsId);
        for (String code : split(barcode)) {
            jdbcTemplate.update("INSERT INTO wms_goods_barcode (id,tenant_id,goods_id,barcode,status,logic_del,version,create_time) "
                            + "VALUES (?,?,?,?,1,1,0,NOW()) "
                            + "ON DUPLICATE KEY UPDATE goods_id=VALUES(goods_id), status=1, logic_del=1, update_time=NOW()",
                    IdWorker.getId(), tenantId, goodsId, code);
        }
    }

    public void deleteByGoods(Long goodsId) {
        if (goodsId == null) {
            return;
        }
        jdbcTemplate.update("DELETE FROM wms_goods_barcode WHERE tenant_id=? AND goods_id=?",
                TenantContext.require(), goodsId);
    }

    /** 跨货品重复条码检查，返回第一个冲突条码。 */
    public String findConflict(Long goodsId, String barcode) {
        long tenantId = TenantContext.require();
        for (String code : split(barcode)) {
            var rows = jdbcTemplate.queryForList(
                    "SELECT goods_id FROM wms_goods_barcode WHERE tenant_id=? AND barcode=? AND goods_id<>? AND logic_del=1 LIMIT 1",
                    tenantId, code, goodsId == null ? -1L : goodsId);
            if (!rows.isEmpty()) {
                return code;
            }
        }
        return null;
    }

    private Set<String> split(String barcode) {
        Set<String> result = new LinkedHashSet<>();
        if (barcode == null || barcode.isBlank()) {
            return result;
        }
        for (String item : barcode.split("[,，]")) {
            String code = item.trim();
            if (!code.isEmpty()) {
                result.add(code);
            }
        }
        return result;
    }
}

