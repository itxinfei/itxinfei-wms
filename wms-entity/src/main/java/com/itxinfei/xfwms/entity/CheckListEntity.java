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
@TableName("wms_check_list")
@Schema(description = "盘点清单")
public class CheckListEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("master_id") private Long masterId;
    @TableField("task_id") private Long taskId;
    @TableField("stock_id") private Long stockId;
    @TableField("warehouse_code") private String warehouseCode;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_code") private String areaCode;
    @TableField("area_name") private String areaName;
    @TableField("location_code") private String locationCode;
    @TableField("location_name") private String locationName;
    @TableField("owner_code") private String ownerCode;
    @TableField("owner_name") private String ownerName;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_bar_code") private String goodsBarCode;
    @TableField("goods_name") private String goodsName;
    @TableField("batch_no") private String batchNo;
    @TableField("stock_num") private BigDecimal stockNum;
    @TableField("check_num") private BigDecimal checkNum;
    @TableField("difference_num") private BigDecimal differenceNum;
    @TableField("diff_reason") private String diffReason;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
}
