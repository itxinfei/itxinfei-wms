package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import com.itxinfei.xfwms.common.base.Save;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 库位
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_location")
@Schema(description = "库位")
public class LocationEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "仓库ID")
    @NotNull(message = "仓库不能为空", groups = {Save.class})
    @TableField("warehouse_id")
    private Long warehouseId;

    @Schema(description = "库区ID")
    @NotNull(message = "库区不能为空", groups = {Save.class})
    @TableField("area_id")
    private Long areaId;

    @Schema(description = "编码")
    @NotEmpty(message = "编码不能为空", groups = {Save.class})
    @Size(max = 50, message = "编码长度不能超过50")
    @TableField("code")
    private String code;

    @Schema(description = "名称")
    @Size(max = 50, message = "名称长度不能超过50")
    @TableField("name")
    private String name;

    @Schema(description = "行")
    @TableField("row_no")
    private Integer rowNo;

    @Schema(description = "列")
    @TableField("col_no")
    private Integer colNo;

    @Schema(description = "层")
    @TableField("layer_no")
    private Integer layerNo;

    @Schema(description = "类型 STORAGE存储 TEMP暂存 PICK拣选 EXCEPT异常")
    @Size(max = 20, message = "类型长度不能超过20")
    @TableField("type")
    private String type;

    @Schema(description = "容积")
    @TableField("max_volume")
    private BigDecimal maxVolume;

    @Schema(description = "承重")
    @TableField("max_weight")
    private BigDecimal maxWeight;

    @Schema(description = "最大件数")
    @TableField("max_num")
    private Integer maxNum;

    @Schema(description = "状态 0禁用 1空闲 2占用 3锁定")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
