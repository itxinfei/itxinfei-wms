package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 收货任务
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_receiving")
@Schema(description = "收货任务")
public class ReceivingEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "任务号")
    @TableField("code")
    private String code;

    @Schema(description = "入库单ID")
    @TableField("receipt_id")
    private Long receiptId;

    @Schema(description = "仓库ID")
    @TableField("warehouse_id")
    private Long warehouseId;

    @Schema(description = "作业库区ID")
    @TableField("area_id")
    private Long areaId;

    @Schema(description = "货主ID")
    @TableField("owner_id")
    private Long ownerId;

    @Schema(description = "作业组")
    @TableField("work_group")
    private String workGroup;

    @Schema(description = "作业员ID")
    @TableField("operator_id")
    private Long operatorId;

    @Schema(description = "作业员")
    @TableField("operator_name")
    private String operatorName;

    @Schema(description = "计划数量")
    @TableField("plan_num")
    private Integer planNum;

    @Schema(description = "实收数量")
    @TableField("received_num")
    private Integer receivedNum;

    @Schema(description = "状态 0待分配 1收货中 2收货完成 3已取消")
    @TableField("status")
    private Integer status;

    @Schema(description = "开始时间")
    @TableField("start_time")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @TableField("end_time")
    private LocalDateTime endTime;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;
}
