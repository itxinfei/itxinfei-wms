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
@TableName("wms_outbound_list")
@Schema(description = "出库单明细")
public class OutboundListEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("master_id") private Long masterId;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_name") private String goodsName;
    @TableField("batch_no") private String batchNo;
    @TableField("outbound_num") private BigDecimal outboundNum;
    @TableField("picking_num") private BigDecimal pickingNum;
    @TableField("difference_num") private BigDecimal differenceNum;
    @TableField("stock_id") private Long stockId;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
    @TableField(exist = false) private String locationCode;
    @TableField(exist = false) private String locationName;
    @TableField(exist = false) private String barCode;
}