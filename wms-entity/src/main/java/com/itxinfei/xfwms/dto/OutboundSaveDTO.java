package com.itxinfei.xfwms.dto;

import com.itxinfei.xfwms.entity.OutboundEntity;
import com.itxinfei.xfwms.entity.OutboundListEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OutboundSaveDTO extends OutboundEntity {
    private List<OutboundListEntity> lists;
    private List<OutboundListEntity> idList;
}