package com.itxinfei.wms.dto;

import com.itxinfei.wms.entity.OutboundEntity;
import com.itxinfei.wms.entity.OutboundListEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OutboundSaveDTO extends OutboundEntity {
    private List<OutboundListEntity> lists;
    private List<OutboundListEntity> idList;
}