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
 * 库区
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_area")
@Schema(description = "库区")
public class AreaEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "仓库ID")
    @NotNull(message = "仓库不能为空", groups = {Save.class})
    @TableField("warehouse_id")
    private Long warehouseId;

    @Schema(description = "编码")
    @NotEmpty(message = "编码不能为空", groups = {Save.class})
    @Size(max = 50, message = "编码长度不能超过50")
    @TableField("code")
    private String code;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = {Save.class})
    @Size(max = 50, message = "名称长度不能超过50")
    @TableField("name")
    private String name;

    @Schema(description = "面积")
    @TableField("surface")
    private BigDecimal surface;

    @Schema(description = "用途")
    @Size(max = 50, message = "用途长度不能超过50")
    @TableField("purpose")
    private String purpose;

    @Schema(description = "库位数量")
    @TableField("included_num")
    private Integer includedNum;

    @Schema(description = "状态 0停用 1启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
