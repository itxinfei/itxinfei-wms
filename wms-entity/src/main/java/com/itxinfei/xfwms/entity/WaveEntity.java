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
@TableName("wms_wave")
@Schema(description = "波次")
public class WaveEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("status") private Integer status;
    @TableField("order_num") private Integer orderNum;
    @TableField("picking_num") private BigDecimal pickingNum;
    @TableField("real_num") private BigDecimal realNum;
    @TableField("difference_num") private BigDecimal differenceNum;
    @TableField("remark") private String remark;
}
