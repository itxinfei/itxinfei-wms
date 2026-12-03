package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.SysTenantMapper;
import com.itxinfei.xfwms.dao.SysUserMapper;
import com.itxinfei.xfwms.dao.WarehouseMapper;
import com.itxinfei.xfwms.entity.SysTenantEntity;
import com.itxinfei.xfwms.entity.SysUserEntity;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/**
 * 租户配额校验。只在新增用户/仓库时调用，不改变已有数据。
 * max_user / max_warehouse 为 0 或空表示不限制。
 */
@Service
public class TenantQuotaService {

    private final Object userQuotaLock = new Object();
    private final Object warehouseQuotaLock = new Object();

    private final SysTenantMapper tenantMapper;
    private final SysUserMapper userMapper;
    private final WarehouseMapper warehouseMapper;

    public TenantQuotaService(SysTenantMapper tenantMapper, SysUserMapper userMapper,
                              WarehouseMapper warehouseMapper) {
        this.tenantMapper = tenantMapper;
        this.userMapper = userMapper;
        this.warehouseMapper = warehouseMapper;
    }

    /**
     * 在同一把锁内完成“校验 + 新增”，避免同实例并发请求同时越过上限。
     */
    public <T> T withUserQuota(Supplier<T> action) {
        synchronized (userQuotaLock) {
            checkUserQuota();
            return action.get();
        }
    }

    public <T> T withWarehouseQuota(Supplier<T> action) {
        synchronized (warehouseQuotaLock) {
            checkWarehouseQuota();
            return action.get();
        }
    }

    public void checkUserQuota() {
        SysTenantEntity tenant = currentTenant();
        checkQuota("用户", tenant.getMaxUser(),
                userMapper.selectCount(new LambdaQueryWrapper<SysUserEntity>()));
    }

    public void checkWarehouseQuota() {
        SysTenantEntity tenant = currentTenant();
        checkQuota("仓库", tenant.getMaxWarehouse(),
                warehouseMapper.selectCount(new LambdaQueryWrapper<WarehouseEntity>()));
    }

    private SysTenantEntity currentTenant() {
        SysTenantEntity tenant = tenantMapper.selectById(TenantContext.require());
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_NOT_EXIST);
        }
        return tenant;
    }

    private void checkQuota(String label, Integer max, Long used) {
        if (max == null || max <= 0 || used < max) {
            return;
        }
        throw new BizException(ErrorCode.TENANT_QUOTA_EXCEEDED,
                "租户" + label + "数已达上限 " + max + "，不能再新增");
    }
}
