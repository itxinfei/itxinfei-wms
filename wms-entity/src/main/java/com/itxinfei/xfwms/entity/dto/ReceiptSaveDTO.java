package com.itxinfei.xfwms.entity.dto;

import com.itxinfei.xfwms.entity.ReceiptEntity;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.List;

/**
 * 入库单保存入参：表头 + 明细行
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "入库单保存入参")
public class ReceiptSaveDTO extends ReceiptEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "明细行")
    private List<ReceiptListEntity> lists;
}
