package com.itxinfei.xfwms.common.tenant;

import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;

/**
 * 租户上下文。必须在请求结束、异步任务结束时 clear，否则线程池会串数据。
 */
public final class TenantContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        HOLDER.set(tenantId);
    }

    public static Long get() {
        return HOLDER.get();
    }

    public static Long require() {
        Long tenantId = HOLDER.get();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_REQUIRED);
        }
        return tenantId;
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 包装异步/定时任务，保证子线程拿到同一租户。
     */
    public static Runnable wrap(Runnable task) {
        Long tenantId = get();
        return () -> {
            Long previous = get();
            try {
                set(tenantId);
                task.run();
            } finally {
                if (previous == null) {
                    clear();
                } else {
                    set(previous);
                }
            }
        };
    }
}
