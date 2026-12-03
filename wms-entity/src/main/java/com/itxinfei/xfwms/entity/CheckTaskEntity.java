package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_check_task")
@Schema(description = "盘点任务")
public class CheckTaskEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("master_id") private Long masterId;
    @TableField("check_code") private String checkCode;
    @TableField("type") private String type;
    @TableField("check_num") private Integer checkNum;
    @TableField("dimension") private String dimension;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("stock_total") private Integer stockTotal;
    @TableField("check_total") private Integer checkTotal;
    @TableField("difference_num") private Integer differenceNum;
    @TableField("person_name") private String personName;
    @TableField("plan_task_time") private LocalDateTime planTaskTime;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
    /** 所属盘点单是否盲盘，仅用于接口返回，不落库 */
    @TableField(exist = false) private Boolean blind;
}
