package com.itxinfei.xfwms.controller;

import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.dto.LoginDTO;
import com.itxinfei.xfwms.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 登录相关。路径沿用前端既有 /users/*，避免改前端契约。
 */
@RestController
@RequestMapping("/users")
@Tag(name = "认证")
public class UserController extends BaseController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody @Validated LoginDTO data) {
        return success(authService.login(data));
    }

    @Operation(summary = "当前用户信息")
    @PostMapping("/info")
    public R<Map<String, Object>> info() {
        return success(authService.currentUser());
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout();
        return success();
    }
}
