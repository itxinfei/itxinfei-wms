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
 * 承运商
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_carrier")
@Schema(description = "承运商")
public class CarrierEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "编码")
    @NotEmpty(message = "编码不能为空", groups = {Save.class})
    @Size(max = 50, message = "编码长度不能超过50")
    @TableField("code")
    private String code;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = {Save.class})
    @Size(max = 100, message = "名称长度不能超过100")
    @TableField("name")
    private String name;

    @Schema(description = "联系人")
    @Size(max = 20, message = "联系人长度不能超过20")
    @TableField("person_name")
    private String personName;

    @Schema(description = "电话")
    @Size(max = 20, message = "电话长度不能超过20")
    @TableField("phone")
    private String phone;

    @Schema(description = "承运类型")
    @Size(max = 20, message = "承运类型长度不能超过20")
    @TableField("carrier_type")
    private String carrierType;

    @Schema(description = "状态 0停用 1启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
