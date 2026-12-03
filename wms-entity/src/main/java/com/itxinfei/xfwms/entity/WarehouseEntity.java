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
 * 仓库
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_warehouse")
@Schema(description = "仓库")
public class WarehouseEntity extends BaseEntity {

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

    @Schema(description = "类型 中转仓:ZZ、加工仓:JG、储备仓:CB、冷藏仓:LC")
    @NotEmpty(message = "类型不能为空", groups = {Save.class})
    @Size(max = 10, message = "类型长度不能超过10")
    @TableField("type")
    private String type;

    @Schema(description = "省市区描述")
    @TableField("location")
    private String location;

    @Schema(description = "省")
    @NotEmpty(message = "省不能为空", groups = {Save.class})
    @Size(max = 10, message = "省长度不能超过10")
    @TableField("province")
    private String province;

    @Schema(description = "市")
    @NotEmpty(message = "市不能为空", groups = {Save.class})
    @Size(max = 10, message = "市长度不能超过10")
    @TableField("city")
    private String city;

    @Schema(description = "区")
    @NotEmpty(message = "区不能为空", groups = {Save.class})
    @Size(max = 10, message = "区长度不能超过10")
    @TableField("area")
    private String area;

    @Schema(description = "详细地址")
    @Size(max = 100, message = "详细地址长度不能超过100")
    @TableField("address")
    private String address;

    @Schema(description = "面积")
    @TableField("surface")
    private java.math.BigDecimal surface;

    @Schema(description = "负责人id")
    @TableField("person_id")
    private Long personId;

    @Schema(description = "负责人姓名")
    @NotEmpty(message = "负责人姓名不能为空", groups = {Save.class})
    @Size(max = 10, message = "负责人姓名长度不能超过10")
    @TableField("person_name")
    private String personName;

    @Schema(description = "联系电话")
    @Size(max = 20, message = "联系电话长度不能超过20")
    @TableField("phone")
    private String phone;

    @Schema(description = "库区数量")
    @TableField("included_num")
    private Integer includedNum;

    @Schema(description = "上架规则 MERGE 同货品合并优先、EMPTY 空库位优先、CAPACITY 容量优先")
    @TableField("putaway_strategy")
    private String putawayStrategy;

    @Schema(description = "状态 0 停用 1 启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注长度不能超过255")
    @TableField("remark")
    private String remark;
}
