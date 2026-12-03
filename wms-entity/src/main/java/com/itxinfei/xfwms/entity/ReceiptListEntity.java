package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDate;

/**
 * 入库单明细
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_receipt_list")
@Schema(description = "入库单明细")
public class ReceiptListEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "入库单ID")
    @NotNull(message = "入库单不能为空", groups = {})
    @TableField("master_id")
    private Long masterId;

    @Schema(description = "货品ID")
    @NotNull(message = "货品不能为空", groups = {})
    @TableField("goods_id")
    private Long goodsId;

    @Schema(description = "货品编码")
    @TableField("goods_code")
    private String goodsCode;

    @Schema(description = "货品名称")
    @TableField("goods_name")
    private String goodsName;

    @Schema(description = "计划数量")
    @TableField("plan_num")
    private Integer planNum;

    @Schema(description = "实收数量")
    @TableField("received_num")
    private Integer receivedNum;

    @Schema(description = "破损数量")
    @TableField("damaged_num")
    private Integer damagedNum;

    @Schema(description = "批次号")
    @TableField("batch_no")
    private String batchNo;

    @Schema(description = "生产日期")
    @TableField("produce_date")
    private LocalDate produceDate;

    @Schema(description = "过期日期")
    @TableField("expire_date")
    private LocalDate expireDate;

    @Schema(description = "作业库区ID（按库区拆收货任务）")
    @TableField("area_id")
    private Long areaId;

    @Schema(description = "货主ID（按货主拆收货任务）")
    @TableField("owner_id")
    private Long ownerId;

    @Schema(description = "作业组（按作业组拆收货任务）")
    @TableField("work_group")
    private String workGroup;

    @Schema(description = "所属收货任务ID")
    @TableField("receiving_id")
    private Long receivingId;

    @Schema(description = "条码（PDA 展示，不落库）")
    @TableField(exist = false)
    private String barCode;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;
}
