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
@TableName("wms_increase_decrease")
@Schema(description = "库存损益单")
public class IncreaseDecreaseEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("task_id") private Long taskId;
    @TableField("task_code") private String taskCode;
    @TableField("stock_id") private Long stockId;
    @TableField("id_source") private String idSource;
    @TableField("id_num") private BigDecimal idNum;
    @TableField("id_money") private BigDecimal idMoney;
    @TableField("status") private Integer status;
    @TableField("approver") private String approver;
    @TableField("approve_time") private LocalDateTime approveTime;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_name") private String areaName;
    @TableField("location_name") private String locationName;
    @TableField("owner_name") private String ownerName;
    @TableField("goods_name") private String goodsName;
    @TableField("remark") private String remark;
}
