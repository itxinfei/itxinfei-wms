package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_transfer_item")
@Schema(description = "跨仓调拨明细")
public class TransferItemEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("master_id") private Long masterId;
    @TableField("stock_id") private Long stockId;
    @TableField("source_location_id") private Long sourceLocationId;
    @TableField("source_location_code") private String sourceLocationCode;
    @TableField("source_location_name") private String sourceLocationName;
    @TableField("target_location_id") private Long targetLocationId;
    @TableField("target_location_code") private String targetLocationCode;
    @TableField("target_location_name") private String targetLocationName;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_name") private String goodsName;
    @TableField("batch_no") private String batchNo;
    @TableField("produce_date") private LocalDate produceDate;
    @TableField("expire_date") private LocalDate expireDate;
    @TableField("plan_num") private BigDecimal planNum;
    @TableField("remark") private String remark;
}
