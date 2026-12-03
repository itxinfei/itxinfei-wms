package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import com.itxinfei.xfwms.common.base.Save;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 货品
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_goods")
@Schema(description = "货品")
public class GoodsEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "编码/SKU")
    @NotEmpty(message = "编码不能为空", groups = {Save.class})
    @Size(max = 50, message = "编码长度不能超过50")
    @TableField("code")
    private String code;

    @Schema(description = "条码，多个用英文逗号分隔")
    @Size(max = 255, message = "条码长度不能超过255")
    @TableField("barcode")
    private String barcode;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = {Save.class})
    @Size(max = 100, message = "名称长度不能超过100")
    @TableField("name")
    private String name;

    @Schema(description = "货品类型ID")
    @TableField("type_id")
    private Long typeId;

    @Schema(description = "规格")
    @Size(max = 100, message = "规格长度不能超过100")
    @TableField("spec")
    private String spec;

    @Schema(description = "单位")
    @Size(max = 20, message = "单位长度不能超过20")
    @TableField("unit")
    private String unit;

    @Schema(description = "体积(m³)")
    @TableField("volume")
    private BigDecimal volume;

    @Schema(description = "重量(kg)")
    @TableField("weight")
    private BigDecimal weight;

    @Schema(description = "保质期(天)")
    @TableField("shelf_life_days")
    private Integer shelfLifeDays;

    @Schema(description = "安全库存，0 表示不参与低库存预警")
    @TableField("safety_stock")
    private BigDecimal safetyStock;

    @Schema(description = "存储要求 NORMAL常温 COLD冷藏 FROZEN冷冻 DRY防潮")
    @Size(max = 20, message = "存储要求长度不能超过20")
    @TableField("storage_type")
    private String storageType;

    @Schema(description = "状态 0停用 1启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
