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
@TableName("wms_stock_record")
@Schema(description = "库存流水")
public class StockRecordEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("type") private String type;
    @TableField("way") private String way;
    @TableField("source_id") private Long sourceId;
    @TableField("code") private String code;
    @TableField("location_id") private Long locationId;
    @TableField("location_name") private String locationName;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_name") private String goodsName;
    @TableField("batch_no") private String batchNo;
    @TableField("original") private BigDecimal original;
    @TableField("original_free") private BigDecimal originalFree;
    @TableField("alteration") private BigDecimal alteration;
    @TableField("result") private BigDecimal result;
    @TableField("result_free") private BigDecimal resultFree;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
}