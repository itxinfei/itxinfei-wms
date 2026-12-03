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
@TableName("wms_process_source")
@Schema(description = "库内加工投料明细")
public class ProcessSourceEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("master_id") private Long masterId;
    @TableField("stock_id") private Long stockId;
    @TableField("location_id") private Long locationId;
    @TableField("location_code") private String locationCode;
    @TableField("location_name") private String locationName;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_name") private String goodsName;
    @TableField("batch_no") private String batchNo;
    @TableField("plan_num") private BigDecimal planNum;
    @TableField("remark") private String remark;
}
