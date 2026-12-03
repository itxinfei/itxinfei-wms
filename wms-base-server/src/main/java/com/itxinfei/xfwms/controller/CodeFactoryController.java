package com.itxinfei.xfwms.controller;

import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.factory.CodeFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前端新建单据/主数据前取号。
 * 每天按租户、前缀独立自增，格式「前缀 + yyyyMMdd + 4 位流水」。
 */
@Tag(name = "取号")
@RestController
@RequestMapping("/codeFactory")
public class CodeFactoryController extends BaseController {

    private final CodeFactory codeFactory;

    public CodeFactoryController(CodeFactory codeFactory) {
        this.codeFactory = codeFactory;
    }

    @Operation(summary = "获取下一个编码")
    @GetMapping("/next/{type}")
    public R<String> next(@PathVariable String type) {
        String prefix = type == null ? "" : type.trim().toUpperCase();
        if (!prefix.matches("[A-Z]{2,8}")) {
            throw new BizException("编码类型不合法：" + type);
        }
        return success(codeFactory.nextCode(prefix));
    }
}
