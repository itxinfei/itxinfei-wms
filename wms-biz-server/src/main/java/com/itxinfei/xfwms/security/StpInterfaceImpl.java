package com.itxinfei.xfwms.security;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.json.JSONUtil;
import com.itxinfei.xfwms.dao.SysRolePermissionMapper;
import com.itxinfei.xfwms.dao.SysUserMapper;
import com.itxinfei.xfwms.entity.SysUserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * biz-server 自己的权限数据源，与 base-server 共用 sys_user / sys_role_permission 与 Redis 缓存。
 */
@Slf4j
@Component
public class StpInterfaceImpl implements StpInterface {

    private final SysUserMapper userMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final StringRedisTemplate redisTemplate;

    public StpInterfaceImpl(SysUserMapper userMapper, SysRolePermissionMapper rolePermissionMapper,
                            StringRedisTemplate redisTemplate) {
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        SysUserEntity user = findUser(loginId);
        if (user == null || user.getRoleCode() == null || user.getRoleCode().isBlank()) {
            return List.of();
        }
        String cacheKey = "perm:" + user.getTenantId() + ":" + loginId;
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return JSONUtil.toList(cached, String.class);
            }
        } catch (Exception ignored) {
            // Redis 不可用时直接查库
        }
        try {
            List<String> permissions = rolePermissionMapper.selectPermissions(user.getRoleCode());
            if (permissions == null || permissions.isEmpty()) {
                permissions = "ADMIN".equals(user.getRoleCode()) ? List.of("*") : List.of();
            }
            try {
                redisTemplate.opsForValue().set(cacheKey, JSONUtil.toJsonStr(permissions), Duration.ofMinutes(30));
            } catch (Exception ignored) {
                // 缓存失败不影响鉴权
            }
            return permissions;
        } catch (Exception e) {
            log.warn("查询权限失败: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        SysUserEntity user = findUser(loginId);
        if (user == null || user.getRoleCode() == null || user.getRoleCode().isBlank()) {
            return List.of();
        }
        return List.of(user.getRoleCode());
    }

    private SysUserEntity findUser(Object loginId) {
        if (loginId == null) {
            return null;
        }
        try {
            return userMapper.selectById(Long.valueOf(loginId.toString()));
        } catch (Exception e) {
            log.warn("查询用户失败 loginId={}, {}", loginId, e.getMessage());
            return null;
        }
    }
}
