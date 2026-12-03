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
 * 上架任务
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_grounding")
@Schema(description = "上架任务")
public class GroundingEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "任务号")
    @TableField("code")
    private String code;

    @Schema(description = "入库单ID")
    @TableField("receipt_id")
    private Long receiptId;

    @Schema(description = "收货任务ID")
    @TableField("receiving_id")
    private Long receivingId;

    @Schema(description = "入库单明细ID")
    @TableField("list_id")
    private Long listId;

    @Schema(description = "货品ID")
    @TableField("goods_id")
    private Long goodsId;

    @Schema(description = "货品编码")
    @TableField("goods_code")
    private String goodsCode;

    @Schema(description = "货品名称")
    @TableField("goods_name")
    private String goodsName;

    @Schema(description = "批次号")
    @TableField("batch_no")
    private String batchNo;

    @Schema(description = "库区ID")
    @TableField("area_id")
    private Long areaId;

    @Schema(description = "库位ID")
    @TableField("location_id")
    private Long locationId;

    @Schema(description = "待上架数量")
    @TableField("plan_num")
    private Integer planNum;

    @Schema(description = "已上架数量")
    @TableField("put_num")
    private Integer putNum;

    @Schema(description = "状态 0待分配 1上架中 2上架完成 3已取消")
    @TableField("status")
    private Integer status;

    @Schema(description = "作业员ID")
    @TableField("operator_id")
    private Long operatorId;

    @Schema(description = "作业员")
    @TableField("operator_name")
    private String operatorName;

    @Schema(description = "开始时间")
    @TableField("start_time")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @TableField("end_time")
    private LocalDateTime endTime;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "条码（PDA 展示，不落库）")
    @TableField(exist = false)
    private String barCode;

    @Schema(description = "建议库位ID（PDA 展示，不落库）")
    @TableField(exist = false)
    private Long suggestLocationId;

    @Schema(description = "建议库位编码（PDA 展示，不落库）")
    @TableField(exist = false)
    private String suggestLocationCode;

    @Schema(description = "建议库位名称（PDA 展示，不落库）")
    @TableField(exist = false)
    private String suggestLocationName;
}
