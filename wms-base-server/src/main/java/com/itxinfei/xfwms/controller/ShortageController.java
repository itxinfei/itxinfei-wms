package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.ShortageEntity;
import com.itxinfei.xfwms.service.ShortageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/shortage")
@Tag(name = "出库缺货记录")
public class ShortageController extends BaseController {

    private final ShortageService shortageService;

    public ShortageController(ShortageService shortageService) {
        this.shortageService = shortageService;
    }

    @Operation(summary = "分页查询缺货记录")
    @GetMapping("/page")
    public R<Page<ShortageEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ShortageEntity> page = getPage();
        IPage<ShortageEntity> result = shortageService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "不分页查询缺货记录")
    @GetMapping("/list")
    public R<List<ShortageEntity>> list(@RequestParam Map<String, Object> data) {
        return success(shortageService.list(data));
    }

    @Operation(summary = "更新缺货处理状态")
    @PutMapping("/status")
    public R<Void> status(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        Integer status = Integer.valueOf(String.valueOf(data.get("status")));
        ShortageEntity update = new ShortageEntity();
        update.setId(id);
        update.setStatus(status);
        if (data.get("remark") != null) {
            update.setRemark(String.valueOf(data.get("remark")));
        }
        shortageService.updateById(update);
        return success();
    }
}
