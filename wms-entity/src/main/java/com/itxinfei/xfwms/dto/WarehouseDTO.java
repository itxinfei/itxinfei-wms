package com.itxinfei.xfwms.dto;

import com.itxinfei.xfwms.entity.WarehouseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 仓库新增/修改入参
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "仓库入参")
public class WarehouseDTO extends WarehouseEntity {
}
