package com.itxinfei.xfwms.config;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.SysRolePermissionMapper;
import com.itxinfei.xfwms.dao.SysTenantMapper;
import com.itxinfei.xfwms.dao.SysUserMapper;
import com.itxinfei.xfwms.entity.SysTenantEntity;
import com.itxinfei.xfwms.entity.SysUserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 开发环境初始化：建默认租户、管理员、角色权限。
 * 生产环境必须关闭（security.dev-init=false）。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "security", name = "dev-init", havingValue = "true")
public class DevInitRunner implements ApplicationRunner {

    private static final List<String> ADMIN_PERMISSIONS = List.of(
            "*",
            "warehouse:list", "warehouse:add", "warehouse:edit", "warehouse:del"
    );

    private final SysTenantMapper tenantMapper;
    private final SysUserMapper userMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${security.dev-tenant-code:default}")
    private String tenantCode;

    @Value("${security.dev-username:admin}")
    private String username;

    @Value("${security.dev-password:123456}")
    private String password;

    public DevInitRunner(SysTenantMapper tenantMapper,
                         SysUserMapper userMapper,
                         SysRolePermissionMapper rolePermissionMapper,
                         PasswordEncoder passwordEncoder) {
        this.tenantMapper = tenantMapper;
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        SysTenantEntity tenant = tenantMapper.selectOne(
                Wrappers.<SysTenantEntity>lambdaQuery().eq(SysTenantEntity::getCode, tenantCode));
        if (tenant == null) {
            tenant = new SysTenantEntity();
            tenant.setCode(tenantCode);
            tenant.setName("演示租户");
            tenant.setStatus(1);
            tenant.setMaxUser(50);
            tenant.setMaxWarehouse(10);
            tenant.setCreateTime(LocalDateTime.now());
            tenant.setUpdateTime(LocalDateTime.now());
            tenantMapper.insert(tenant);
            log.info("初始化租户: {} -> id={}", tenantCode, tenant.getId());
        }

        TenantContext.set(tenant.getId());
        try {
            SysUserEntity user = userMapper.selectOne(
                    Wrappers.<SysUserEntity>lambdaQuery().eq(SysUserEntity::getUsername, username));
            if (user == null) {
                user = new SysUserEntity();
                user.setUsername(username);
                user.setPassword(passwordEncoder.encode(password));
                user.setName("管理员");
                user.setRoleCode("ADMIN");
                user.setStatus(1);
                user.setAvatar("");
                user.setIntroduction("开发环境初始化账号");
                user.setEmail("");
                userMapper.insert(user);
                log.info("初始化管理员: {}/{}", username, password);
            }

            List<String> exist = rolePermissionMapper.selectPermissions("ADMIN");
            if (exist == null || exist.isEmpty()) {
                for (String permission : ADMIN_PERMISSIONS) {
                    rolePermissionMapper.insertPermission(
                            IdWorker.getId(), tenant.getId(), "ADMIN", permission);
                }
                log.info("初始化 ADMIN 权限 {} 条", ADMIN_PERMISSIONS.size());
            }
        } finally {
            TenantContext.clear();
        }
    }
}
