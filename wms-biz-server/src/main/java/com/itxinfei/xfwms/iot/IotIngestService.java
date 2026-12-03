package com.itxinfei.xfwms.iot;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.AlarmRecordMapper;
import com.itxinfei.xfwms.dao.AlarmRuleMapper;
import com.itxinfei.xfwms.dao.DeviceMapper;
import com.itxinfei.xfwms.dao.IotRejectLogMapper;
import com.itxinfei.xfwms.entity.AlarmRecordEntity;
import com.itxinfei.xfwms.entity.AlarmRuleEntity;
import com.itxinfei.xfwms.entity.DeviceEntity;
import com.itxinfei.xfwms.entity.IotRejectLogEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class IotIngestService {

    private final DeviceMapper deviceMapper;
    private final AlarmRuleMapper ruleMapper;
    private final AlarmRecordMapper recordMapper;
    private final IotRejectLogMapper rejectLogMapper;
    private final InfluxService influxService;
    private final StringRedisTemplate redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final com.itxinfei.xfwms.config.IotProperties properties;

    private static final long DEVICE_CACHE_MS = 60_000L;
    private static final long RULE_CACHE_MS = 30_000L;
    private static final long HEARTBEAT_THROTTLE_MS = 30_000L;
    private final Map<String, DeviceEntity> deviceCache = new ConcurrentHashMap<>();
    private final Map<String, Long> deviceCacheAt = new ConcurrentHashMap<>();
    private final Map<String, Long> heartbeatAt = new ConcurrentHashMap<>();
    private final Map<String, List<AlarmRuleEntity>> ruleCache = new ConcurrentHashMap<>();
    private final Map<String, Long> ruleCacheAt = new ConcurrentHashMap<>();
    private final Map<String, Boolean> breachState = new ConcurrentHashMap<>();

    public IotIngestService(DeviceMapper deviceMapper,
                            AlarmRuleMapper ruleMapper,
                            AlarmRecordMapper recordMapper,
                            IotRejectLogMapper rejectLogMapper,
                            InfluxService influxService,
                            StringRedisTemplate redisTemplate,
                            JdbcTemplate jdbcTemplate,
                            com.itxinfei.xfwms.config.IotProperties properties) {
        this.deviceMapper = deviceMapper;
        this.ruleMapper = ruleMapper;
        this.recordMapper = recordMapper;
        this.rejectLogMapper = rejectLogMapper;
        this.influxService = influxService;
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    public void ingest(Long tenantId, String deviceCode, Map<String, Double> metrics, long seq, Long timestampMs) {
        if (tenantId == null || deviceCode == null) {
            return;
        }
        TenantContext.set(tenantId);
        try {
            DeviceEntity device = device(tenantId, deviceCode);
            if (device == null) {
                reject(tenantId, deviceCode, "unknown-device", "设备未登记");
                return;
            }
            if (device.getStatus() != null && (device.getStatus() == 2 || device.getStatus() == 3)) {
                reject(tenantId, deviceCode, "device-disabled", "设备已停用或报修");
                return;
            }
            long ts = timestampMs == null || timestampMs <= 0 ? System.currentTimeMillis() : timestampMs;
            long earliest = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24);
            if (ts < earliest) {
                reject(tenantId, deviceCode, "stale-ts", "时间戳超过 24 小时");
                return;
            }
            String heartbeatKey = tenantId + ":" + device.getId();
            Long lastHeartbeat = heartbeatAt.get(heartbeatKey);
            if (lastHeartbeat == null || System.currentTimeMillis() - lastHeartbeat >= HEARTBEAT_THROTTLE_MS) {
                heartbeatAt.put(heartbeatKey, System.currentTimeMillis());
                deviceMapper.update(null, Wrappers.<DeviceEntity>lambdaUpdate()
                        .eq(DeviceEntity::getId, device.getId())
                        .set(DeviceEntity::getStatus, 1)
                        .set(DeviceEntity::getLastHeartbeat, LocalDateTime.now()));
            }

            for (Map.Entry<String, Double> entry : metrics.entrySet()) {
                Double value = entry.getValue();
                if (value == null) {
                    continue;
                }
                influxService.writeMetric(tenantId, device.getId(), device.getDeviceType(),
                        entry.getKey(), value, seq, ts);
                evaluate(device, entry.getKey(), BigDecimal.valueOf(value), ts);
            }
        } finally {
            TenantContext.clear();
        }
    }

    public void updateStatus(Long tenantId, String deviceCode, String payload) {
        if (tenantId == null || deviceCode == null) {
            return;
        }
        TenantContext.set(tenantId);
        try {
            DeviceEntity device = deviceMapper.selectOne(
                    Wrappers.<DeviceEntity>lambdaQuery().eq(DeviceEntity::getDeviceCode, deviceCode));
            if (device == null) {
                reject(tenantId, deviceCode, "status", "设备未登记");
                return;
            }
            int status = payload != null && payload.contains("online") ? 1
                    : payload != null && payload.contains("error") ? 3 : 0;
            deviceMapper.update(null, Wrappers.<DeviceEntity>lambdaUpdate()
                    .eq(DeviceEntity::getId, device.getId())
                    .set(DeviceEntity::getStatus, status)
                    .set(DeviceEntity::getLastHeartbeat, LocalDateTime.now()));
        } finally {
            TenantContext.clear();
        }
    }

    private DeviceEntity device(Long tenantId, String deviceCode) {
        String key = tenantId + ":" + deviceCode;
        Long cachedAt = deviceCacheAt.get(key);
        if (cachedAt != null && System.currentTimeMillis() - cachedAt < DEVICE_CACHE_MS) {
            return deviceCache.get(key);
        }
        DeviceEntity device = deviceMapper.selectOne(
                Wrappers.<DeviceEntity>lambdaQuery().eq(DeviceEntity::getDeviceCode, deviceCode));
        if (device != null) {
            deviceCache.put(key, device);
            deviceCacheAt.put(key, System.currentTimeMillis());
        }
        return device;
    }

    private List<AlarmRuleEntity> rules(Long tenantId, String metric) {
        String key = tenantId + ":" + metric;
        Long cachedAt = ruleCacheAt.get(key);
        if (cachedAt != null && System.currentTimeMillis() - cachedAt < RULE_CACHE_MS) {
            return ruleCache.getOrDefault(key, List.of());
        }
        List<AlarmRuleEntity> rules = ruleMapper.selectList(Wrappers.<AlarmRuleEntity>lambdaQuery()
                .eq(AlarmRuleEntity::getEnabled, 1)
                .eq(AlarmRuleEntity::getMetric, metric));
        ruleCache.put(key, rules);
        ruleCacheAt.put(key, System.currentTimeMillis());
        return rules;
    }

    public void invalidateDeviceCache(String deviceCode) {
        deviceCache.keySet().removeIf(key -> key.endsWith(":" + deviceCode));
        deviceCacheAt.keySet().removeIf(key -> key.endsWith(":" + deviceCode));
    }

    private void evaluate(DeviceEntity device, String metric, BigDecimal value, long ts) {
        List<AlarmRuleEntity> rules = rules(TenantContext.require(), metric);
        if (rules.isEmpty()) {
            return;
        }
        for (AlarmRuleEntity rule : rules) {
            if (rule.getDeviceType() != null && !rule.getDeviceType().isBlank()
                    && !rule.getDeviceType().equals(device.getDeviceType())) {
                continue;
            }
            if (rule.getAreaId() != null && !rule.getAreaId().equals(device.getAreaId())) {
                continue;
            }
            boolean breach = breach(rule.getOperator(), value, rule.getThreshold());
            String key = "iot:breach:" + rule.getId() + ":" + device.getId();
            String stateKey = rule.getId() + ":" + device.getId();
            if (breach) {
                breachState.put(stateKey, Boolean.TRUE);
                long durationMs = (rule.getDurationSec() == null ? 0 : rule.getDurationSec()) * 1000L;
                if (durationMs > 0) {
                    String first = redisTemplate.opsForValue().get(key);
                    if (first == null) {
                        redisTemplate.opsForValue().set(key, String.valueOf(ts), Duration.ofSeconds(durationMs + 120));
                        continue;
                    }
                    if (System.currentTimeMillis() - Long.parseLong(first) < durationMs) {
                        continue;
                    }
                }
                trigger(device, rule, value);
            } else if (breachState.remove(stateKey) != null) {
                redisTemplate.delete(key);
                recover(device, rule);
            }
        }
    }

    private void trigger(DeviceEntity device, AlarmRuleEntity rule, BigDecimal value) {
        int dedup = rule.getDedupMinutes() == null ? 5 : rule.getDedupMinutes();
        long recent = recordMapper.selectCount(Wrappers.<AlarmRecordEntity>lambdaQuery()
                .eq(AlarmRecordEntity::getRuleId, rule.getId())
                .eq(AlarmRecordEntity::getDeviceId, device.getId())
                .ne(AlarmRecordEntity::getStatus, "CLOSED")
                .ge(AlarmRecordEntity::getTriggerTime, LocalDateTime.now().minusMinutes(dedup)));
        if (recent > 0) {
            return;
        }
        AlarmRecordEntity record = new AlarmRecordEntity();
        record.setRuleId(rule.getId());
        record.setRuleName(rule.getName());
        record.setDeviceId(device.getId());
        record.setDeviceCode(device.getDeviceCode());
        record.setMetric(rule.getMetric());
        record.setLevel(rule.getLevel());
        record.setStatus("TRIGGERED");
        record.setTriggerValue(value);
        record.setTriggerTime(LocalDateTime.now());
        record.setMessage(rule.getName() + "：设备 " + device.getDeviceCode() + " 指标 " + rule.getMetric()
                + " = " + value + "，阈值 " + rule.getOperator() + " " + rule.getThreshold());
        recordMapper.insert(record);
        log.info("IOT 报警触发 rule={} device={} value={}", rule.getName(), device.getDeviceCode(), value);
    }

    private void recover(DeviceEntity device, AlarmRuleEntity rule) {
        recordMapper.update(null, Wrappers.<AlarmRecordEntity>lambdaUpdate()
                .eq(AlarmRecordEntity::getRuleId, rule.getId())
                .eq(AlarmRecordEntity::getDeviceId, device.getId())
                .in(AlarmRecordEntity::getStatus, "TRIGGERED", "ACKED")
                .set(AlarmRecordEntity::getStatus, "RECOVERED")
                .set(AlarmRecordEntity::getRecoverTime, LocalDateTime.now()));
    }

    private boolean breach(String operator, BigDecimal value, BigDecimal threshold) {
        if (threshold == null) {
            return false;
        }
        int compare = value.compareTo(threshold);
        return switch (operator == null ? "" : operator) {
            case "gt" -> compare > 0;
            case "lt" -> compare < 0;
            case "eq" -> compare == 0;
            case "ne" -> compare != 0;
            default -> false;
        };
    }

    @Scheduled(fixedDelay = 30_000L, initialDelay = 30_000L)
    public void detectOffline() {
        List<Map<String, Object>> tenants = jdbcTemplate.queryForList(
                "select id from sys_tenant where status = 1 and logic_del = 1");
        for (Map<String, Object> row : tenants) {
            Long tenantId = ((Number) row.get("id")).longValue();
            TenantContext.set(tenantId);
            try {
                LocalDateTime threshold = LocalDateTime.now()
                        .minusSeconds((long) properties.getHeartbeatSeconds() * properties.getOfflineMultiplier());
                List<DeviceEntity> devices = deviceMapper.selectList(Wrappers.<DeviceEntity>lambdaQuery()
                        .eq(DeviceEntity::getStatus, 1)
                        .lt(DeviceEntity::getLastHeartbeat, threshold));
                for (DeviceEntity device : devices) {
                    deviceMapper.update(null, Wrappers.<DeviceEntity>lambdaUpdate()
                            .eq(DeviceEntity::getId, device.getId())
                            .set(DeviceEntity::getStatus, 0));
                    List<AlarmRuleEntity> rules = ruleMapper.selectList(Wrappers.<AlarmRuleEntity>lambdaQuery()
                            .eq(AlarmRuleEntity::getEnabled, 1)
                            .eq(AlarmRuleEntity::getMetric, "heartbeat"));
                    for (AlarmRuleEntity rule : rules) {
                        if (rule.getDeviceType() == null || rule.getDeviceType().isBlank()
                                || rule.getDeviceType().equals(device.getDeviceType())) {
                            trigger(device, rule, BigDecimal.ZERO);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("离线检测失败 tenant={}, {}", tenantId, e.getMessage());
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void reject(Long tenantId, String deviceCode, String topic, String reason) {
        try {
            TenantContext.set(tenantId);
            IotRejectLogEntity log = new IotRejectLogEntity();
            log.setDeviceCode(deviceCode);
            log.setTopic(topic);
            log.setPayload("");
            log.setReason(reason);
            rejectLogMapper.insert(log);
        } catch (Exception ignored) {
        } finally {
            TenantContext.clear();
        }
    }
}
