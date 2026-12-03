package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_handover_outbound")
@Schema(description = "交接任务与出库单映射")
public class HandoverOutboundEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("handover_id") private Long handoverId;
    @TableField("outbound_id") private Long outboundId;
    @TableField("outbound_code") private String outboundCode;
}
