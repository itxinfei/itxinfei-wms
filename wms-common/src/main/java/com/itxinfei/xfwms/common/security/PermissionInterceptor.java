package com.itxinfei.xfwms.common.security;

import cn.dev33.satoken.stp.StpUtil;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 接口级权限：按「模块:动作」约定从 URI/Method 推导权限码，注解鉴权的轻量替代，避免 100+ 接口逐个漏标。
 * 未识别的路径放行，登录与租户隔离仍由 SaInterceptor/TenantInterceptor 保证。
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!StpUtil.isLogin()) {
            return true;
        }
        if (StpUtil.getPermissionList().contains("*")) {
            return true;
        }
        String code = resolve(request);
        if (code == null) {
            return true;
        }
        if (!StpUtil.hasPermission(code)) {
            throw new BizException(ErrorCode.NO_PERMISSION, "无权访问该功能：" + code);
        }
        return true;
    }

    String resolve(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/ai/channel")) {
            return "ai:edit";
        }
        if (uri.startsWith("/users") || uri.startsWith("/pda") || uri.startsWith("/actuator")
                || uri.startsWith("/home") || uri.startsWith("/codeFactory") || uri.equals("/ai/status")
                || uri.startsWith("/v3/") || uri.startsWith("/swagger") || uri.startsWith("/webjars")) {
            return null;
        }
        String[] parts = uri.split("/");
        if (parts.length < 2 || parts[1].isBlank()) {
            return null;
        }
        String module = normalize(parts[1]);
        if ("iot".equals(parts[1]) && parts.length > 2) {
            module = "alarm".equals(parts[2]) ? "alarm" : "device";
        }
        String method = request.getMethod();
        String last = parts[parts.length - 1].toLowerCase();
        if (last.matches("distribute|complete|cancel|audit|upload|export")) {
            return module + ":" + last;
        }
        if ("GET".equals(method)) {
            if (last.matches("page|pagedetail")) {
                return module + ":page";
            }
            if (last.matches("list|listdetail|tree|vague|sum|stockids|goodsids|metrics|status|overview|quota|todo|sumlist|areausestatus|stockusestatus|safety")) {
                return module + ":list";
            }
            return module + ":get";
        }
        if ("POST".equals(method)) {
            if (module.equals("owner") && last.equals("batch")) {
                return "owner:edit";
            }
            if (uri.startsWith("/outbound/picking")) {
                return "outbound:add";
            }
            return module + ":add";
        }
        if ("PUT".equals(method)) {
            if (uri.startsWith("/increaseDecrease/change")) {
                return "increaseDecrease:audit";
            }
            return module + ":edit";
        }
        if ("DELETE".equals(method)) {
            return module + ":del";
        }
        return null;
    }

    private String normalize(String module) {
        return switch (module) {
            case "receiptList" -> "receipt";
            case "outboundList" -> "outbound";
            case "checkList", "checkTask" -> "check";
            case "stockRecord" -> "stock";
            case "ownerLocation" -> "owner";
            case "goodsType" -> "goods";
            case "iot" -> "device";
            default -> module;
        };
    }
}
