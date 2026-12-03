package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_shortage")
@Schema(description = "拣货缺货记录")
public class ShortageEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("master_id") private Long masterId;
    @TableField("outbound_code") private String outboundCode;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("owner_id") private Long ownerId;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_name") private String goodsName;
    @TableField("plan_num") private BigDecimal planNum;
    @TableField("picked_num") private BigDecimal pickedNum;
    @TableField("shortage_num") private BigDecimal shortageNum;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
}
