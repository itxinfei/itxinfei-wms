package com.itxinfei.xfwms.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.SysRolePermissionMapper;
import com.itxinfei.xfwms.dao.SysTenantMapper;
import com.itxinfei.xfwms.dao.SysUserMapper;
import com.itxinfei.xfwms.dto.LoginDTO;
import com.itxinfei.xfwms.entity.DeviceEntity;
import com.itxinfei.xfwms.entity.SysTenantEntity;
import com.itxinfei.xfwms.entity.SysUserEntity;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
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
    private final DeviceService deviceService;
    private final StringRedisTemplate redisTemplate;
    private final AuditLogService auditLogService;

    @Value("${security.captcha-enabled:false}")
    private boolean captchaEnabled;

    public AuthService(SysTenantMapper tenantMapper,
                       SysUserMapper userMapper,
                       SysRolePermissionMapper rolePermissionMapper,
                       PasswordEncoder passwordEncoder,
                       DeviceService deviceService,
                       StringRedisTemplate redisTemplate,
                       AuditLogService auditLogService) {
        this.tenantMapper = tenantMapper;
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.passwordEncoder = passwordEncoder;
        this.deviceService = deviceService;
        this.redisTemplate = redisTemplate;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> login(LoginDTO dto) {
        if (captchaEnabled) {
            validateCaptcha(dto);
        }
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
            String failKey = "login:fail:" + tenantCode + ":" + dto.getUser().trim();
            String lockKey = "login:lock:" + tenantCode + ":" + dto.getUser().trim();
            if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))) {
                throw new BizException(ErrorCode.LOGIN_FAILED, "账号已锁定，请 15 分钟后再试");
            }
            SysUserEntity user = userMapper.selectOne(
                    Wrappers.<SysUserEntity>lambdaQuery()
                            .eq(SysUserEntity::getUsername, dto.getUser().trim())
                            .eq(SysUserEntity::getStatus, 1));
            if (user == null || !matches(dto.getPwd(), user.getPassword())) {
                recordLoginFailure(failKey, lockKey);
                throw new BizException(ErrorCode.LOGIN_FAILED);
            }
            redisTemplate.delete(failKey);

            String device = dto.getLoginType() == null || dto.getLoginType().isBlank()
                    ? "pc" : dto.getLoginType().trim();
            long timeout = "pda".equals(device) ? PDA_TIMEOUT : PC_TIMEOUT;

            DeviceEntity pdaDevice = null;
            if ("pda".equals(device)) {
                String deviceCode = dto.getDeviceCode();
                if (deviceCode == null || deviceCode.isBlank()) {
                    throw new BizException(ErrorCode.DEVICE_NOT_AUTH, "PDA 登录必须携带设备编码");
                }
                pdaDevice = deviceService.lambdaQuery()
                        .eq(DeviceEntity::getDeviceCode, deviceCode.trim())
                        .one();
                if (pdaDevice == null) {
                    throw new BizException(ErrorCode.DEVICE_NOT_AUTH);
                }
                if (pdaDevice.getStatus() != null && (pdaDevice.getStatus() == 2 || pdaDevice.getStatus() == 3)) {
                    throw new BizException(ErrorCode.DEVICE_NOT_AUTH, "设备已停用或报修");
                }
                kickPreviousPda(deviceCode.trim());
            }

            StpUtil.login(user.getId(), new SaLoginParameter().setDevice(device).setTimeout(timeout));

            StpUtil.getSession().set("tenantId", tenant.getId());
            StpUtil.getSession().set("tenantCode", tenant.getCode());
            StpUtil.getSession().set("username", user.getUsername());
            StpUtil.getSession().set("roleCode", user.getRoleCode());
            if (pdaDevice != null) {
                StpUtil.getSession().set("deviceCode", pdaDevice.getDeviceCode());
                rememberPdaToken(pdaDevice.getDeviceCode());
                deviceService.lambdaUpdate()
                        .eq(DeviceEntity::getId, pdaDevice.getId())
                        .set(DeviceEntity::getStatus, 1)
                        .set(DeviceEntity::getLastHeartbeat, LocalDateTime.now())
                        .update();
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("token", StpUtil.getTokenValue());
            result.put("user", toUserMap(user, tenant));
            auditLogService.login(tenant.getId(), tenantCode, user.getUsername(), device,
                    dto.getDeviceCode(), clientIp(), userAgent(), true, "登录成功");
            return result;
        } catch (BizException e) {
            auditLogService.login(tenant.getId(), tenantCode, dto.getUser(), dto.getLoginType(),
                    dto.getDeviceCode(), clientIp(), userAgent(), false, e.getMessage());
            throw e;
        } finally {
            TenantContext.clear();
        }
    }

    private void validateCaptcha(LoginDTO dto) {
        if (dto.getCaptchaKey() == null || dto.getCaptchaKey().isBlank()
                || dto.getCaptchaCode() == null || dto.getCaptchaCode().isBlank()) {
            throw new BizException("请输入验证码");
        }
        String key = "captcha:" + dto.getCaptchaKey().trim();
        String expected = redisTemplate.opsForValue().get(key);
        redisTemplate.delete(key);
        if (expected == null || !expected.equalsIgnoreCase(dto.getCaptchaCode().trim())) {
            throw new BizException("验证码错误或已过期");
        }
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    private String userAgent() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attrs == null ? null : attrs.getRequest().getHeader("User-Agent");
        } catch (Exception e) {
            return null;
        }
    }

    private void recordLoginFailure(String failKey, String lockKey) {
        try {
            Long count = redisTemplate.opsForValue().increment(failKey);
            redisTemplate.expire(failKey, Duration.ofMinutes(10));
            if (count != null && count >= 5) {
                redisTemplate.opsForValue().set(lockKey, "1", Duration.ofMinutes(15));
                redisTemplate.delete(failKey);
            }
        } catch (Exception e) {
            log.warn("登录失败计数写入失败: {}", e.getMessage());
        }
    }

    private void kickPreviousPda(String deviceCode) {
        try {
            String key = "pda:device:" + deviceCode;
            String oldToken = redisTemplate.opsForValue().get(key);
            if (oldToken != null && !oldToken.isBlank()) {
                StpUtil.getStpLogic().logoutByTokenValue(oldToken);
            }
        } catch (Exception e) {
            log.warn("PDA 设备踢人失败 device={}, {}", deviceCode, e.getMessage());
        }
    }

    private void rememberPdaToken(String deviceCode) {
        try {
            redisTemplate.opsForValue().set("pda:device:" + deviceCode, StpUtil.getTokenValue(), Duration.ofHours(8));
        } catch (Exception e) {
            log.warn("PDA 设备 token 记录失败 device={}, {}", deviceCode, e.getMessage());
        }
    }

    public Map<String, Object> currentUser() {        long userId = StpUtil.getLoginIdAsLong();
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
