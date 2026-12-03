package com.itxinfei.xfwms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "跨仓调拨请求")
public class TransferSaveDTO {
    @Schema(description = "源仓ID")
    private Long sourceWarehouseId;
    @Schema(description = "目标仓ID")
    private Long targetWarehouseId;
    @Schema(description = "货主ID")
    private Long ownerId;
    @Schema(description = "备注")
    private String remark;
    @Schema(description = "调拨明细")
    private List<Item> items;

    @Data
    @Schema(description = "调拨明细行")
    public static class Item {
        @Schema(description = "源库存ID")
        private Long stockId;
        @Schema(description = "目标库位ID")
        private Long targetLocationId;
        @Schema(description = "调拨数量")
        private BigDecimal planNum;
        @Schema(description = "备注")
        private String remark;
    }
}
