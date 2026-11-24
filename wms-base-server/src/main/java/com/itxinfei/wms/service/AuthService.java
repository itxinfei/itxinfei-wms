package com.itxinfei.wms.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.ErrorCode;
import com.itxinfei.wms.common.tenant.TenantContext;
import com.itxinfei.wms.dao.SysRolePermissionMapper;
import com.itxinfei.wms.dao.SysTenantMapper;
import com.itxinfei.wms.dao.SysUserMapper;
import com.itxinfei.wms.dto.LoginDTO;
import com.itxinfei.wms.entity.SysTenantEntity;
import com.itxinfei.wms.entity.SysUserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录与用户信息。租户解析 -> 查用户 -> sa-token 登录 -> 租户写会话。
 */
@Slf4j
@Service
public class AuthService {

    private static final String DEFAULT_TENANT_CODE = "default";
    private static final long PC_TIMEOUT = 7 * 24 * 3600L;
    private static final long PDA_TIMEOUT = 8 * 3600L;

    private final SysTenantMapper tenantMapper;
    private final SysUserMapper userMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(SysTenantMapper tenantMapper,
                       SysUserMapper userMapper,
                       SysRolePermissionMapper rolePermissionMapper,
                       PasswordEncoder passwordEncoder) {
        this.tenantMapper = tenantMapper;
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> login(LoginDTO dto) {
        String tenantCode = dto.getTenantCode() == null || dto.getTenantCode().isBlank()
                ? DEFAULT_TENANT_CODE : dto.getTenantCode().trim();

        SysTenantEntity tenant = tenantMapper.selectOne(
                Wrappers.<SysTenantEntity>lambdaQuery().eq(SysTenantEntity::getCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_NOT_EXIST);
        }
        if (tenant.getStatus() == null || tenant.getStatus() != 1) {
            throw new BizException(ErrorCode.TENANT_DISABLED, "租户已停用");
        }
        if (tenant.getExpireTime() != null && tenant.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.TENANT_DISABLED, "租户已到期");
        }

        TenantContext.set(tenant.getId());
        try {
            SysUserEntity user = userMapper.selectOne(
                    Wrappers.<SysUserEntity>lambdaQuery()
                            .eq(SysUserEntity::getUsername, dto.getUser().trim())
                            .eq(SysUserEntity::getStatus, 1));
            if (user == null || !matches(dto.getPwd(), user.getPassword())) {
                throw new BizException(ErrorCode.LOGIN_FAILED);
            }

            String device = dto.getLoginType() == null || dto.getLoginType().isBlank()
                    ? "pc" : dto.getLoginType().trim();
            long timeout = "pda".equals(device) ? PDA_TIMEOUT : PC_TIMEOUT;
            StpUtil.login(user.getId(), new SaLoginParameter().setDevice(device).setTimeout(timeout));

            StpUtil.getSession().set("tenantId", tenant.getId());
            StpUtil.getSession().set("tenantCode", tenant.getCode());
            StpUtil.getSession().set("username", user.getUsername());
            StpUtil.getSession().set("roleCode", user.getRoleCode());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("token", StpUtil.getTokenValue());
            result.put("user", toUserMap(user, tenant));
            return result;
        } finally {
            TenantContext.clear();
        }
    }

    public Map<String, Object> currentUser() {
        long userId = StpUtil.getLoginIdAsLong();
        SysUserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户不存在或已停用");
        }
        SysTenantEntity tenant = tenantMapper.selectById(TenantContext.require());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", toUserMap(user, tenant));
        return result;
    }

    public void logout() {
        StpUtil.logout();
    }

    private Map<String, Object> toUserMap(SysUserEntity user, SysTenantEntity tenant) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("name", user.getName() == null ? user.getUsername() : user.getName());
        map.put("avatar", user.getAvatar() == null ? "" : user.getAvatar());
        map.put("introduction", user.getIntroduction() == null ? "" : user.getIntroduction());
        map.put("email", user.getEmail() == null ? "" : user.getEmail());
        map.put("roles", user.getRoleCode() == null ? List.of() : List.of(user.getRoleCode()));
        map.put("permissions", loadPermissions(user));
        if (tenant != null) {
            map.put("tenantId", tenant.getId());
            map.put("tenantCode", tenant.getCode());
            map.put("tenantName", tenant.getName());
        }
        return map;
    }

    private List<String> loadPermissions(SysUserEntity user) {
        if (user.getRoleCode() == null || user.getRoleCode().isBlank()) {
            return List.of();
        }
        try {
            List<String> permissions = rolePermissionMapper.selectPermissions(user.getRoleCode());
            return permissions == null ? new ArrayList<>() : permissions;
        } catch (Exception e) {
            log.warn("加载权限失败 role={}, {}", user.getRoleCode(), e.getMessage());
            return List.of();
        }
    }

    private boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        try {
            return passwordEncoder.matches(rawPassword, encodedPassword);
        } catch (IllegalArgumentException e) {
            log.warn("密码格式非法，非 BCrypt 密文: {}", e.getMessage());
            return false;
        }
    }
}
