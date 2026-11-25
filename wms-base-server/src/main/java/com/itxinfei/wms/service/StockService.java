package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.StockMapper;
import com.itxinfei.wms.entity.StockEntity;
import org.springframework.stereotype.Service;

@Service
public class StockService extends CrudServiceImpl<StockMapper, StockEntity> {

    private final LocationLockService locationLockService;

    public StockService(LocationLockService locationLockService) {
        this.locationLockService = locationLockService;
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
}
