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
@TableName("wms_handover")
@Schema(description = "交接任务")
public class HandoverEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("master_id") private Long masterId;
    @TableField("outbound_code") private String outboundCode;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("carrier_id") private Long carrierId;
    @TableField("carrier_name") private String carrierName;
    @TableField("bill_code") private String billCode;
    @TableField("delivery_type") private String deliveryType;
    @TableField("driver_name") private String driverName;
    @TableField("driver_phone") private String driverPhone;
    @TableField("handover_name") private String handoverName;
    @TableField("vehicle_no") private String vehicleNo;
    @TableField("actual_num") private BigDecimal actualNum;
    @TableField("mismatch_reason") private String mismatchReason;
    @TableField("audit_approver") private String auditApprover;
    @TableField("audit_time") private LocalDateTime auditTime;
    @TableField("status") private Integer status;
    @TableField("completion_time") private LocalDateTime completionTime;
    @TableField("remark") private String remark;
}