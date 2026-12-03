package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.entity.HandoverEntity;
import com.itxinfei.xfwms.entity.HandoverOutboundEntity;
import com.itxinfei.xfwms.entity.OutboundEntity;
import com.itxinfei.xfwms.factory.CodeFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class HandoverGroupService {

    private final HandoverService handoverService;
    private final HandoverOutboundService linkService;
    private final CodeFactory codeFactory;

    public HandoverGroupService(HandoverService handoverService,
                                HandoverOutboundService linkService,
                                CodeFactory codeFactory) {
        this.handoverService = handoverService;
        this.linkService = linkService;
        this.codeFactory = codeFactory;
    }

    /**
     * 拣货完成后挂接交接任务：同仓库、同承运商且待分配的任务合并，承运商为空时单独建单。
     */
    @Transactional(rollbackFor = Exception.class)
    public HandoverEntity attach(OutboundEntity outbound) {
        return attach(outbound, null);
    }

    /**
     * 挂接交接任务。手工新建时传入 draft，仅用于补全新任务或已有任务中为空的交接信息。
     */
    @Transactional(rollbackFor = Exception.class)
    public HandoverEntity attach(OutboundEntity outbound, HandoverEntity draft) {
        HandoverEntity target = findGroup(outbound);
        if (target == null) {
            target = new HandoverEntity();
            target.setCode(codeFactory.nextCode(CodeConstant.HANDOVER));
            target.setMasterId(outbound.getId());
            target.setWarehouseId(outbound.getWarehouseId());
            target.setWarehouseName(outbound.getWarehouseName());
            target.setCarrierId(outbound.getCarrierId());
            target.setCarrierName(outbound.getCarrierName());
            target.setStatus(0);
            if (draft != null) {
                fillIfBlank(target, draft);
            }
            handoverService.save(target);
        } else if (draft != null && fillIfBlank(target, draft)) {
            handoverService.updateById(target);
        }
        link(target, outbound);
        return target;
    }

    private boolean fillIfBlank(HandoverEntity target, HandoverEntity draft) {
        boolean changed = false;
        if (!StringUtils.hasText(target.getHandoverName()) && StringUtils.hasText(draft.getHandoverName())) {
            target.setHandoverName(draft.getHandoverName());
            changed = true;
        }
        if (!StringUtils.hasText(target.getDriverName()) && StringUtils.hasText(draft.getDriverName())) {
            target.setDriverName(draft.getDriverName());
            changed = true;
        }
        if (!StringUtils.hasText(target.getDriverPhone()) && StringUtils.hasText(draft.getDriverPhone())) {
            target.setDriverPhone(draft.getDriverPhone());
            changed = true;
        }
        if (!StringUtils.hasText(target.getVehicleNo()) && StringUtils.hasText(draft.getVehicleNo())) {
            target.setVehicleNo(draft.getVehicleNo());
            changed = true;
        }
        if (!StringUtils.hasText(target.getRemark()) && StringUtils.hasText(draft.getRemark())) {
            target.setRemark(draft.getRemark());
            changed = true;
        }
        return changed;
    }

    private HandoverEntity findGroup(OutboundEntity outbound) {
        boolean hasCarrier = outbound.getCarrierId() != null
                || (outbound.getCarrierName() != null && !outbound.getCarrierName().isBlank());
        if (!hasCarrier) {
            return null;
        }
        var query = handoverService.lambdaQuery()
                .eq(HandoverEntity::getStatus, 0)
                .orderByDesc(HandoverEntity::getCreateTime)
                .last("limit 1");
        if (outbound.getWarehouseId() != null) {
            query.eq(HandoverEntity::getWarehouseId, outbound.getWarehouseId());
        } else {
            query.isNull(HandoverEntity::getWarehouseId);
        }
        if (outbound.getCarrierId() != null) {
            query.eq(HandoverEntity::getCarrierId, outbound.getCarrierId());
        } else {
            query.eq(HandoverEntity::getCarrierName, outbound.getCarrierName());
        }
        return query.one();
    }

    @Transactional(rollbackFor = Exception.class)
    public void link(HandoverEntity handover, OutboundEntity outbound) {
        long exists = linkService.lambdaQuery()
                .eq(HandoverOutboundEntity::getHandoverId, handover.getId())
                .eq(HandoverOutboundEntity::getOutboundId, outbound.getId())
                .count();
        if (exists > 0) {
            return;
        }
        HandoverOutboundEntity link = new HandoverOutboundEntity();
        link.setHandoverId(handover.getId());
        link.setOutboundId(outbound.getId());
        link.setOutboundCode(outbound.getCode());
        linkService.save(link);
        handover.setOutboundCode(rebuildOutboundCode(handover.getId(), outbound.getCode()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void unlinkAll(Long handoverId) {
        linkService.lambdaUpdate()
                .eq(HandoverOutboundEntity::getHandoverId, handoverId)
                .remove();
    }

    public List<HandoverOutboundEntity> links(Long handoverId) {
        return linkService.lambdaQuery()
                .eq(HandoverOutboundEntity::getHandoverId, handoverId)
                .orderByAsc(HandoverOutboundEntity::getId)
                .list();
    }

    public HandoverEntity activeTaskOf(Long outboundId) {
        if (outboundId == null) {
            return null;
        }
        List<HandoverOutboundEntity> links = linkService.lambdaQuery()
                .eq(HandoverOutboundEntity::getOutboundId, outboundId)
                .list();
        for (HandoverOutboundEntity link : links) {
            HandoverEntity task = handoverService.getById(link.getHandoverId());
            if (task != null && task.getStatus() != null && task.getStatus() != 3) {
                return task;
            }
        }
        return null;
    }

    public List<Long> outboundIds(HandoverEntity handover) {
        List<HandoverOutboundEntity> links = links(handover.getId());
        if (links.isEmpty()) {
            return handover.getMasterId() == null ? List.of() : List.of(handover.getMasterId());
        }
        return links.stream()
                .map(HandoverOutboundEntity::getOutboundId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    public List<String> outboundCodes(Long handoverId) {
        return links(handoverId).stream()
                .map(HandoverOutboundEntity::getOutboundCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private String rebuildOutboundCode(Long handoverId, String fallbackCode) {
        List<String> codes = outboundCodes(handoverId);
        if (codes.isEmpty() && fallbackCode != null) {
            codes = List.of(fallbackCode);
        }
        String value = String.join("、", codes);
        if (!value.isBlank()) {
            handoverService.lambdaUpdate()
                    .eq(HandoverEntity::getId, handoverId)
                    .set(HandoverEntity::getOutboundCode, value)
                    .update();
        }
        return value;
    }
}
