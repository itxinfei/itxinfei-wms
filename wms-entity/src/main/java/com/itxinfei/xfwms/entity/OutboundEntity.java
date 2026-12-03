package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_outbound")
@Schema(description = "出库单")
public class OutboundEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("carrier_id") private Long carrierId;
    @TableField("carrier_name") private String carrierName;
    @TableField("type") private String type;
    @TableField("status") private Integer status;
    @TableField("plan_out_time") private LocalDateTime planOutTime;
    @TableField("receiver_name") private String receiverName;
    @TableField("receiver_phone") private String receiverPhone;
    @TableField("receiver_address") private String receiverAddress;
    @TableField("goods_num") private BigDecimal goodsNum;
    @TableField("goods_total") private BigDecimal goodsTotal;
    @TableField("volume_total") private BigDecimal volumeTotal;
    @TableField("wave_status") private Integer waveStatus;
    @TableField("wave_code") private String waveCode;
    @TableField("bill_code") private String billCode;
    @TableField("driver_name") private String driverName;
    @TableField("driver_phone") private String driverPhone;
    @TableField("license") private String license;
    @TableField("cancel_reason") private String cancelReason;
    @TableField("cancel_time") private LocalDateTime cancelTime;
    @TableField("remark") private String remark;
}