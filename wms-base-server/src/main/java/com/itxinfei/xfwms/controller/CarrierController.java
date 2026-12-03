package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.Save;
import com.itxinfei.xfwms.common.base.Update;
import com.itxinfei.xfwms.entity.CarrierEntity;
import com.itxinfei.xfwms.service.CarrierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 承运商
 */
@Slf4j
@RestController
@RequestMapping("/carrier")
@Tag(name = "承运商")
public class CarrierController extends BaseController {

    private final CarrierService carrierService;

    public CarrierController(CarrierService carrierService) {
        this.carrierService = carrierService;
    }

    @Operation(summary = "分页查询承运商")
    @GetMapping("/page")
    public R<IPage<CarrierEntity>> page(@RequestParam Map<String, Object> data) {
        Page<CarrierEntity> page = getPage();
        IPage<CarrierEntity> result = carrierService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询承运商")
    @GetMapping("/list")
    public R<List<CarrierEntity>> list(@RequestParam Map<String, Object> data) {
        return success(carrierService.list(data));
    }

    @Operation(summary = "承运商详情")
    @GetMapping("/{id}")
    public R<CarrierEntity> get(@PathVariable Long id) {
        return success(requireFound(carrierService.getById(id)));
    }

    @Operation(summary = "新增承运商")
    @PostMapping
    public R<CarrierEntity> save(@RequestBody @Validated(Save.class) CarrierEntity data) {
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        carrierService.save(data);
        return success(data);
    }

    @Operation(summary = "修改承运商")
    @PutMapping
    public R<Void> update(@RequestBody @Validated(Update.class) CarrierEntity data) {
        carrierService.updateById(data);
        return success();
    }

    @Operation(summary = "删除承运商")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        carrierService.removeById(id);
        return success();
    }
}
