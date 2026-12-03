package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.SysUserEntity;
import com.itxinfei.xfwms.dao.SysRoleMapper;
import com.itxinfei.xfwms.dao.SysUserMapper;
import com.itxinfei.xfwms.service.TenantQuotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户管理。接口契约见 docs/requirements/02-认证授权与多租户.md 1.3。
 * 登录/登出仍由 UserController 负责，本控制器只处理管理端 CRUD。
 */
@RestController
@RequestMapping("/users")
@Tag(name = "用户管理")
public class UserAdminController extends BaseController {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final TenantQuotaService tenantQuotaService;

    public UserAdminController(SysUserMapper userMapper, SysRoleMapper roleMapper, PasswordEncoder passwordEncoder,
                               TenantQuotaService tenantQuotaService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
        this.tenantQuotaService = tenantQuotaService;
    }

    @Operation(summary = "可选角色")
    @GetMapping("/roles")
    public R<List<Map<String, Object>>> roles() {
        return success(roleMapper.selectEnabledRoles());
    }

    @Operation(summary = "用户分页")
    @GetMapping
    public R<Page<SysUserEntity>> page(@RequestParam Map<String, Object> data) {
        Page<SysUserEntity> page = getPage();
        LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<SysUserEntity>()
                .like(hasText(data.get("user")), SysUserEntity::getUsername, text(data.get("user")))
                .like(hasText(data.get("name")), SysUserEntity::getName, text(data.get("name")))
                .eq(hasText(data.get("status")), SysUserEntity::getStatus, intValue(data.get("status")))
                .orderByDesc(SysUserEntity::getId);
        IPage<SysUserEntity> result = userMapper.selectPage(page, wrapper);
        result.getRecords().forEach(this::hidePassword);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{username}")
    public R<SysUserEntity> get(@PathVariable String username) {
        return success(hidePassword(requireUser(username)));
    }

    @Operation(summary = "管理员建号")
    @PostMapping("/register")
    public R<SysUserEntity> register(@RequestBody SysUserEntity data) {
        if (!hasText(data.getUsername()) || !hasText(data.getPassword())) {
            throw new BizException("登录名和密码不能为空");
        }
        if (findByUsername(data.getUsername().trim()) != null) {
            throw new BizException("登录名已存在");
        }
        return success(tenantQuotaService.withUserQuota(() -> {
            SysUserEntity user = new SysUserEntity();
            user.setUsername(data.getUsername().trim());
            user.setPassword(passwordEncoder.encode(data.getPassword()));
            user.setName(hasText(data.getName()) ? data.getName().trim() : data.getUsername().trim());
            user.setAvatar(data.getAvatar());
            user.setIntroduction(data.getIntroduction());
            user.setEmail(data.getEmail());
            user.setRoleCode(hasText(data.getRoleCode()) ? data.getRoleCode().trim() : "warehouse");
            user.setStatus(data.getStatus() == null ? 1 : data.getStatus());
            userMapper.insert(user);
            return hidePassword(user);
        }));
    }

    @Operation(summary = "修改用户")
    @PutMapping("/{username}")
    public R<Void> update(@PathVariable String username, @RequestBody SysUserEntity data) {
        SysUserEntity user = requireUser(username);
        if (hasText(data.getName())) {
            user.setName(data.getName().trim());
        }
        if (data.getAvatar() != null) {
            user.setAvatar(data.getAvatar());
        }
        if (data.getIntroduction() != null) {
            user.setIntroduction(data.getIntroduction());
        }
        if (data.getEmail() != null) {
            user.setEmail(data.getEmail());
        }
        if (hasText(data.getRoleCode())) {
            user.setRoleCode(data.getRoleCode().trim());
        }
        if (data.getStatus() != null) {
            user.setStatus(data.getStatus());
        }
        if (hasText(data.getPassword())) {
            user.setPassword(passwordEncoder.encode(data.getPassword()));
        }
        userMapper.updateById(user);
        return success();
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{username}")
    public R<Void> delete(@PathVariable String username) {
        SysUserEntity user = requireUser(username);
        if ("admin".equals(user.getUsername())) {
            throw new BizException("默认管理员不可删除");
        }
        userMapper.deleteById(user.getId());
        return success();
    }

    private SysUserEntity requireUser(String username) {
        SysUserEntity user = findByUsername(username);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return user;
    }

    private SysUserEntity findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getUsername, username));
    }

    private <T extends SysUserEntity> T hidePassword(T user) {
        if (user != null) {
            user.setPassword(null);
        }
        return user;
    }

    private boolean hasText(Object value) {
        return value != null && !value.toString().isBlank();
    }

    private String text(Object value) {
        return value == null ? null : value.toString().trim();
    }

    private Integer intValue(Object value) {
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
