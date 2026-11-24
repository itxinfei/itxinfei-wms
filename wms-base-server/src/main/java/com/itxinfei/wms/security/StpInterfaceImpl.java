package com.itxinfei.wms.security;

import cn.dev33.satoken.stp.StpInterface;
import com.itxinfei.wms.dao.SysRolePermissionMapper;
import com.itxinfei.wms.dao.SysUserMapper;
import com.itxinfei.wms.entity.SysUserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * sa-token 权限/角色数据源。M1 走 sys_user.role_code -> sys_role_permission。
 */
@Slf4j
@Component
public class StpInterfaceImpl implements StpInterface {

    private final SysUserMapper userMapper;
    private final SysRolePermissionMapper rolePermissionMapper;

    public StpInterfaceImpl(SysUserMapper userMapper, SysRolePermissionMapper rolePermissionMapper) {
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        SysUserEntity user = findUser(loginId);
        if (user == null || user.getRoleCode() == null || user.getRoleCode().isBlank()) {
            return List.of();
        }
        try {
            List<String> permissions = rolePermissionMapper.selectPermissions(user.getRoleCode());
            if (permissions == null || permissions.isEmpty()) {
                return "ADMIN".equals(user.getRoleCode()) ? List.of("*") : List.of();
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
