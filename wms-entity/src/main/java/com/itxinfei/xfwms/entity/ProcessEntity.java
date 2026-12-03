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
@TableName("wms_process")
@Schema(description = "库内加工/拆合单")
public class ProcessEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("type") private Integer type;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("status") private Integer status;
    @TableField("source_num") private Integer sourceNum;
    @TableField("target_num") private Integer targetNum;
    @TableField("source_qty") private BigDecimal sourceQty;
    @TableField("target_qty") private BigDecimal targetQty;
    @TableField("remark") private String remark;
    @TableField("complete_time") private LocalDateTime completeTime;
}
