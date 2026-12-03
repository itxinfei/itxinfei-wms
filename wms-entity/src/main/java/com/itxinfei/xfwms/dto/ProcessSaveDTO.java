package com.itxinfei.xfwms.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ProcessSaveDTO {
    private Integer type;
    private Long warehouseId;
    private Long ownerId;
    private String remark;
    private List<Source> sources;
    private List<Target> targets;

    @Data
    public static class Source {
        private Long stockId;
        private BigDecimal planNum;
        private String remark;
    }

    @Data
    public static class Target {
        private Long locationId;
        private Long goodsId;
        private String batchNo;
        private LocalDate produceDate;
        private LocalDate expireDate;
        private BigDecimal planNum;
        private String remark;
    }
}
