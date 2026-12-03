package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import com.itxinfei.xfwms.common.base.Save;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 入库单
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_receipt")
@Schema(description = "入库单")
public class ReceiptEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "入库单号（不传由后端生成）")
    @Size(max = 50, message = "入库单号长度不能超过50")
    @TableField("code")
    private String code;

    @Schema(description = "仓库ID")
    @NotNull(message = "仓库不能为空", groups = {Save.class})
    @TableField("warehouse_id")
    private Long warehouseId;

    @Schema(description = "货主ID")
    @NotNull(message = "货主不能为空", groups = {Save.class})
    @TableField("owner_id")
    private Long ownerId;

    @Schema(description = "入库类型")
    @TableField("type")
    private String type;

    @Schema(description = "状态 1新建 2收货中 3已取消 4收货完成 5上架中 6上架完成")
    @TableField("status")
    private Integer status;

    @Schema(description = "计划到货时间")
    @TableField("plan_arrive_time")
    private LocalDateTime planArriveTime;

    @Schema(description = "计划总数量")
    @TableField("plan_num")
    private Integer planNum;

    @Schema(description = "实收总数量")
    @TableField("received_num")
    private Integer receivedNum;

    @Schema(description = "取消原因")
    @TableField("cancel_reason")
    private String cancelReason;

    @Schema(description = "取消时间")
    @TableField("cancel_time")
    private LocalDateTime cancelTime;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
