package com.itxinfei.xfwms.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 接口级权限码推导的契约测试：前端菜单权限与后端校验必须使用同一套码。
 */
class PermissionInterceptorTest {

    private final PermissionInterceptor interceptor = new PermissionInterceptor();

    private String resolve(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        return interceptor.resolve(request);
    }

    @Test
    void pageAndListActions() {
        assertEquals("warehouse:page", resolve("GET", "/warehouse/page"));
        assertEquals("stock:list", resolve("GET", "/stockRecord/list"));
        assertEquals("owner:page", resolve("GET", "/ownerLocation/pageDetail"));
        assertEquals("device:page", resolve("GET", "/iot/device/page"));
        assertEquals("alarm:page", resolve("GET", "/iot/alarm/page"));
    }

    @Test
    void writeActions() {
        assertEquals("outbound:add", resolve("POST", "/outbound/picking"));
        assertEquals("outbound:del", resolve("DELETE", "/outbound/2125446091431219202"));
        assertEquals("increaseDecrease:audit", resolve("PUT", "/increaseDecrease/change"));
        assertEquals("warehouse:edit", resolve("PUT", "/warehouse"));
        assertEquals("owner:edit", resolve("POST", "/owner/batch"));
    }

    @Test
    void dashboardAndFeatureStatusAreNotPermissionGated() {
        assertNull(resolve("GET", "/home/todo"));
        assertNull(resolve("GET", "/home/areaUseStatus"));
        assertNull(resolve("GET", "/ai/status"));
        assertNull(resolve("GET", "/users/info"));
        assertNull(resolve("GET", "/actuator/health"));
    }
}
