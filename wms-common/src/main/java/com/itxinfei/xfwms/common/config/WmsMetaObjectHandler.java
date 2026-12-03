package com.itxinfei.xfwms.common.config;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.common.utils.SpringUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * 自动填充：id、tenant_id、操作人、时间。取不到登录人（定时任务、启动初始化）时跳过，不抛异常。
 */
@Slf4j
public class WmsMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        fillId(metaObject);
        fillTenant(metaObject);

        LocalDateTime now = LocalDateTime.now();
        setIfNull(metaObject, "createTime", now);
        setIfNull(metaObject, "updateTime", now);

        Long userId = currentUserId();
        if (userId != null) {
            setIfNull(metaObject, "createUser", userId);
            setIfNull(metaObject, "updateUser", userId);
        }
        String userName = currentUserName();
        if (userName != null) {
            setIfNull(metaObject, "createName", userName);
            setIfNull(metaObject, "updateName", userName);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        setIfNull(metaObject, "updateTime", LocalDateTime.now());
        Long userId = currentUserId();
        if (userId != null) {
            setIfNull(metaObject, "updateUser", userId);
        }
        String userName = currentUserName();
        if (userName != null) {
            setIfNull(metaObject, "updateName", userName);
        }
    }

    private void fillId(MetaObject metaObject) {
        if (getFieldValByName("id", metaObject) != null) {
            return;
        }
        try {
            IdentifierGenerator generator = SpringUtils.getBean(IdentifierGenerator.class);
            setFieldValByName("id", generator.nextId(metaObject.getOriginalObject()), metaObject);
        } catch (Exception e) {
            log.warn("id 自动填充失败: {}", e.getMessage());
        }
    }

    private void fillTenant(MetaObject metaObject) {
        Long tenantId = TenantContext.get();
        if (tenantId != null && getFieldValByName("tenantId", metaObject) == null) {
            setFieldValByName("tenantId", tenantId, metaObject);
        }
    }

    private void setIfNull(MetaObject metaObject, String field, Object value) {
        if (getFieldValByName(field, metaObject) == null) {
            setFieldValByName(field, value, metaObject);
        }
    }

    private Long currentUserId() {
        try {
            Object loginId = StpUtil.getLoginIdDefaultNull();
            if (loginId == null) {
                return null;
            }
            if (loginId instanceof Number number) {
                return number.longValue();
            }
            return Long.valueOf(loginId.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private String currentUserName() {
        try {
            if (!StpUtil.isLogin()) {
                return null;
            }
            Object username = StpUtil.getSession().get("username");
            return username == null ? null : username.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
