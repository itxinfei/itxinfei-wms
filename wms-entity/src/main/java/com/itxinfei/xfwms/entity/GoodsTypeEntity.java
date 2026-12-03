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

/**
 * 货品类型
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_goods_type")
@Schema(description = "货品类型")
public class GoodsTypeEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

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

    @Schema(description = "出库分配策略 FIFO/FEFO，空表示跟随货主")
    @Size(max = 16, message = "分配策略长度不能超过16")
    @TableField("allocation_strategy")
    private String allocationStrategy;

    @Schema(description = "状态 0停用 1启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
