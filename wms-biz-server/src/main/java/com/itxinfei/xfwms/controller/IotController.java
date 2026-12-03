package com.itxinfei.xfwms.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.config.IotProperties;
import com.itxinfei.xfwms.entity.AlarmRecordEntity;
import com.itxinfei.xfwms.entity.AlarmRuleEntity;
import com.itxinfei.xfwms.entity.DeviceCommandEntity;
import com.itxinfei.xfwms.entity.DeviceEntity;
import com.itxinfei.xfwms.iot.InfluxService;
import com.itxinfei.xfwms.iot.IotIngestService;
import com.itxinfei.xfwms.iot.MqttIngestClient;
import com.itxinfei.xfwms.service.AlarmRecordService;
import com.itxinfei.xfwms.service.AlarmRuleService;
import com.itxinfei.xfwms.service.DeviceBizService;
import com.itxinfei.xfwms.service.DeviceCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/iot")
@Tag(name = "IOT 物联网")
public class IotController extends BaseController {

    private final DeviceBizService deviceService;
    private final AlarmRuleService ruleService;
    private final AlarmRecordService recordService;
    private final DeviceCommandService commandService;
    private final InfluxService influxService;
    private final IotIngestService ingestService;
    private final IotProperties properties;
    private final ObjectProvider<MqttIngestClient> mqttClientProvider;

    public IotController(DeviceBizService deviceService,
                         AlarmRuleService ruleService,
                         AlarmRecordService recordService,
                         DeviceCommandService commandService,
                         InfluxService influxService,
                         IotIngestService ingestService,
                         IotProperties properties,
                         ObjectProvider<MqttIngestClient> mqttClientProvider) {
        this.deviceService = deviceService;
        this.ruleService = ruleService;
        this.recordService = recordService;
        this.commandService = commandService;
        this.influxService = influxService;
        this.ingestService = ingestService;
        this.properties = properties;
        this.mqttClientProvider = mqttClientProvider;
    }

    @Operation(summary = "设备分页")
    @GetMapping("/device/page")
    public R<Page<DeviceEntity>> devicePage(@RequestParam Map<String, Object> data) {
        Page<DeviceEntity> page = getPage();
        IPage<DeviceEntity> result = deviceService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "设备详情")
    @GetMapping("/device/{id}")
    public R<DeviceEntity> device(@PathVariable Long id) {
        return success(deviceService.getById(id));
    }

    @Operation(summary = "新增设备")
    @PostMapping("/device")
    public R<DeviceEntity> addDevice(@RequestBody DeviceEntity data) {
        if (data.getDeviceCode() == null || data.getDeviceCode().isBlank()) {
            throw new BizException("设备编码不能为空");
        }
        if (deviceService.lambdaQuery().eq(DeviceEntity::getDeviceCode, data.getDeviceCode()).count() > 0) {
            throw new BizException("设备编码已存在");
        }
        if (data.getDeviceType() == null || data.getDeviceType().isBlank()) {
            data.setDeviceType("OTHER");
        }
        if (data.getProtocol() == null || data.getProtocol().isBlank()) {
            data.setProtocol("MQTT");
        }
        if (data.getSecret() == null || data.getSecret().isBlank()) {
            data.setSecret(UUID.randomUUID().toString().replace("-", ""));
        }
        data.setStatus(data.getStatus() == null ? 0 : data.getStatus());
        deviceService.save(data);
        return success(data);
    }

    @Operation(summary = "批量导入设备与密钥")
    @PostMapping("/device/import")
    public R<Map<String, Object>> importDevices(@RequestBody Map<String, Object> data) {
        Object raw = data.get("rows");
        if (!(raw instanceof List<?> rows) || rows.isEmpty()) {
            throw new BizException("导入数据不能为空");
        }
        if (rows.size() > 500) {
            throw new BizException("单次最多导入 500 行");
        }

        List<Map<String, Object>> errors = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        Set<String> validCodes = new HashSet<>();
        Set<String> allowedTypes = Set.of("ENV_SENSOR", "PDA", "GATEWAY", "PRINTER", "CAMERA", "ESL", "OTHER");
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<?, ?> row = rows.get(i) instanceof Map<?, ?> map ? map : Map.of();
            String deviceCode = importText(row, "deviceCode");
            if (deviceCode == null || deviceCode.isBlank()) {
                errors.add(importError(i + 1, "", "设备编码不能为空"));
                continue;
            }
            if (deviceCode.length() > 64) {
                errors.add(importError(i + 1, deviceCode, "设备编码不能超过 64 个字符"));
                continue;
            }
            if (!seenCodes.add(deviceCode)) {
                errors.add(importError(i + 1, deviceCode, "文件内设备编码重复"));
                continue;
            }
            validCodes.add(deviceCode);
            codes.add(deviceCode);
        }

        Map<String, DeviceEntity> existing = new HashMap<>();
        if (!codes.isEmpty()) {
            deviceService.lambdaQuery().in(DeviceEntity::getDeviceCode, codes).list()
                    .forEach(device -> existing.put(device.getDeviceCode(), device));
        }

        int created = 0;
        int updated = 0;
        Set<String> processedCodes = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<?, ?> row = rows.get(i) instanceof Map<?, ?> map ? map : Map.of();
            String deviceCode = importText(row, "deviceCode");
            if (deviceCode == null || deviceCode.isBlank() || !validCodes.contains(deviceCode)) {
                continue;
            }
            if (!processedCodes.add(deviceCode)) {
                continue;
            }
            if (deviceCode.length() > 64) {
                continue;
            }
            String secret = importText(row, "secret");
            if (secret != null && secret.length() > 100) {
                errors.add(importError(i + 1, deviceCode, "密钥不能超过 100 个字符"));
                continue;
            }
            String deviceName = importText(row, "deviceName");
            if (deviceName != null && deviceName.length() > 100) {
                errors.add(importError(i + 1, deviceCode, "设备名称不能超过 100 个字符"));
                continue;
            }
            String deviceType = importText(row, "deviceType");
            if (deviceType != null && !deviceType.isBlank() && !allowedTypes.contains(deviceType)) {
                errors.add(importError(i + 1, deviceCode, "不支持的设备类型：" + deviceType));
                continue;
            }
            String protocol = importText(row, "protocol");
            String areaName = importText(row, "areaName");
            String locationCode = importText(row, "locationCode");
            String firmware = importText(row, "firmware");
            String remark = importText(row, "remark");
            if (areaName != null && areaName.length() > 100) {
                errors.add(importError(i + 1, deviceCode, "库区名称不能超过 100 个字符"));
                continue;
            }
            if (locationCode != null && locationCode.length() > 50) {
                errors.add(importError(i + 1, deviceCode, "库位编码不能超过 50 个字符"));
                continue;
            }
            if (remark != null && remark.length() > 255) {
                errors.add(importError(i + 1, deviceCode, "备注不能超过 255 个字符"));
                continue;
            }

            DeviceEntity device = existing.get(deviceCode);
            if (device == null) {
                device = new DeviceEntity();
                device.setDeviceCode(deviceCode);
                device.setDeviceName(deviceName == null || deviceName.isBlank() ? deviceCode : deviceName);
                device.setDeviceType(deviceType == null || deviceType.isBlank() ? "OTHER" : deviceType);
                device.setProtocol(protocol == null || protocol.isBlank() ? "MQTT" : protocol);
                device.setSecret(secret == null || secret.isBlank() ? UUID.randomUUID().toString().replace("-", "") : secret);
                device.setStatus(0);
                device.setWarehouseName(importText(row, "warehouseName"));
                device.setAreaName(areaName);
                device.setLocationCode(locationCode);
                device.setFirmware(firmware);
                device.setRemark(remark);
                if (deviceService.save(device)) {
                    created++;
                } else {
                    errors.add(importError(i + 1, deviceCode, "新增失败"));
                }
            } else {
                if (secret != null && !secret.isBlank()) {
                    device.setSecret(secret);
                }
                if (deviceName != null && !deviceName.isBlank()) {
                    device.setDeviceName(deviceName);
                }
                if (deviceType != null && !deviceType.isBlank()) {
                    device.setDeviceType(deviceType);
                }
                if (protocol != null && !protocol.isBlank()) {
                    device.setProtocol(protocol);
                }
                if (areaName != null && !areaName.isBlank()) {
                    device.setAreaName(areaName);
                }
                if (locationCode != null && !locationCode.isBlank()) {
                    device.setLocationCode(locationCode);
                }
                if (firmware != null && !firmware.isBlank()) {
                    device.setFirmware(firmware);
                }
                if (remark != null && !remark.isBlank()) {
                    device.setRemark(remark);
                }
                if (deviceService.updateById(device)) {
                    updated++;
                } else {
                    errors.add(importError(i + 1, deviceCode, "更新失败"));
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("created", created);
        result.put("updated", updated);
        result.put("failed", errors.size());
        result.put("errors", errors);
        return success(result);
    }

    @Operation(summary = "设备指令记录")
    @GetMapping("/device/{id}/commands")
    public R<List<DeviceCommandEntity>> deviceCommands(@PathVariable Long id) {
        return success(commandService.lambdaQuery()
                .eq(DeviceCommandEntity::getDeviceId, id)
                .orderByDesc(DeviceCommandEntity::getCreateTime)
                .last("LIMIT 20")
                .list());
    }

    @Operation(summary = "下发设备指令")
    @PostMapping("/device/{id}/command")
    public R<DeviceCommandEntity> sendCommand(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        DeviceEntity device = deviceService.getById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        String command = importText(data, "command");
        if (command == null || !Set.of("restart", "calibrate", "config").contains(command)) {
            throw new BizException("不支持的指令类型");
        }
        String payload = importText(data, "payload");
        if (payload != null && payload.length() > 500) {
            throw new BizException("指令参数不能超过 500 个字符");
        }

        DeviceCommandEntity record = new DeviceCommandEntity();
        record.setDeviceId(device.getId());
        record.setDeviceCode(device.getDeviceCode());
        record.setCommand(command);
        record.setPayload(payload);
        record.setStatus("PENDING");
        commandService.save(record);

        if (!properties.isMqttEnabled()) {
            return success(skipCommand(record, "MQTT 未启用，指令未发送"));
        }
        if (device.getStatus() != null && (device.getStatus() == 2 || device.getStatus() == 3)) {
            return success(skipCommand(record, "设备已停用或报修，指令未发送"));
        }
        MqttIngestClient client = mqttClientProvider.getIfAvailable();
        if (client == null || !client.isConnected()) {
            return success(skipCommand(record, "MQTT 未连接，指令未发送"));
        }
        markSent(record);
        try {
            String message = JSONUtil.createObj()
                    .set("cmdId", record.getId())
                    .set("cmd", command)
                    .set("payload", payload == null ? "" : payload)
                    .toString();
            Long tenantId = device.getTenantId() != null ? device.getTenantId() : TenantContext.get();
            if (!client.publishCommand(tenantId, device.getDeviceCode(), message)) {
                markFailed(record, "MQTT 发送失败");
            }
        } catch (Exception e) {
            String message = e.getMessage() == null ? "MQTT 发送异常" : e.getMessage();
            markFailed(record, message.length() > 255 ? message.substring(0, 255) : message);
        }
        DeviceCommandEntity latest = commandService.getById(record.getId());
        return success(latest == null ? record : latest);
    }

    private void markSent(DeviceCommandEntity record) {
        LocalDateTime sentTime = LocalDateTime.now();
        commandService.lambdaUpdate()
                .eq(DeviceCommandEntity::getId, record.getId())
                .eq(DeviceCommandEntity::getStatus, "PENDING")
                .set(DeviceCommandEntity::getStatus, "SENT")
                .set(DeviceCommandEntity::getSentTime, sentTime)
                .update();
        record.setStatus("SENT");
        record.setSentTime(sentTime);
    }

    private void markFailed(DeviceCommandEntity record, String reason) {
        commandService.lambdaUpdate()
                .eq(DeviceCommandEntity::getId, record.getId())
                .in(DeviceCommandEntity::getStatus, "PENDING", "SENT")
                .set(DeviceCommandEntity::getStatus, "FAILED")
                .set(DeviceCommandEntity::getErrorMessage, reason)
                .update();
        record.setStatus("FAILED");
        record.setErrorMessage(reason);
    }

    private DeviceCommandEntity skipCommand(DeviceCommandEntity record, String reason) {
        record.setStatus("SKIPPED");
        record.setErrorMessage(reason);
        commandService.updateById(record);
        return record;
    }

    @Operation(summary = "修改设备")
    @PutMapping("/device")
    public R<Void> updateDevice(@RequestBody DeviceEntity data) {
        deviceService.updateById(data);
        return success();
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/device")
    public R<Void> deleteDevice(@RequestParam Long id) {
        deviceService.removeById(id);
        return success();
    }

    @Operation(summary = "设备指标曲线")
    @GetMapping("/device/{id}/metrics")
    public R<List<Map<String, Object>>> metrics(@PathVariable Long id,
                                                @RequestParam(required = false) String metric,
                                                @RequestParam(required = false, defaultValue = "24 hours") String range,
                                                @RequestParam(required = false) Integer step) {
        DeviceEntity device = deviceService.getById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        return success(influxService.queryMetric(id, metric, range, step == null ? 300 : Math.min(step, 500)));
    }

    @Operation(summary = "设备当前状态")
    @GetMapping("/device/{id}/status")
    public R<Map<String, Object>> deviceStatus(@PathVariable Long id) {
        DeviceEntity device = deviceService.getById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", device.getId());
        result.put("deviceCode", device.getDeviceCode());
        result.put("status", device.getStatus());
        result.put("lastHeartbeat", device.getLastHeartbeat());
        result.put("firmware", device.getFirmware());
        return success(result);
    }

    @Operation(summary = "设备下线/报修等状态变更")
    @PutMapping("/device/status")
    public R<Void> updateDeviceStatus(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        Integer status = Integer.valueOf(String.valueOf(data.get("status")));
        DeviceEntity update = new DeviceEntity();
        update.setId(id);
        update.setStatus(status);
        deviceService.updateById(update);
        return success();
    }

    @Operation(summary = "报警规则分页")
    @GetMapping("/alarm/rule/page")
    public R<Page<AlarmRuleEntity>> rulePage(@RequestParam Map<String, Object> data) {
        Page<AlarmRuleEntity> page = getPage();
        IPage<AlarmRuleEntity> result = ruleService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "报警规则列表")
    @GetMapping("/alarm/rule")
    public R<List<AlarmRuleEntity>> ruleList(@RequestParam Map<String, Object> data) {
        return success(ruleService.list(data));
    }

    @Operation(summary = "新增报警规则")
    @PostMapping("/alarm/rule")
    public R<AlarmRuleEntity> addRule(@RequestBody AlarmRuleEntity data) {
        if (data.getEnabled() == null) {
            data.setEnabled(1);
        }
        if (data.getNotifyChannels() == null) {
            data.setNotifyChannels("station");
        }
        ruleService.save(data);
        return success(data);
    }

    @Operation(summary = "修改报警规则")
    @PutMapping("/alarm/rule")
    public R<Void> updateRule(@RequestBody AlarmRuleEntity data) {
        ruleService.updateById(data);
        return success();
    }

    @Operation(summary = "删除报警规则")
    @DeleteMapping("/alarm/rule")
    public R<Void> deleteRule(@RequestParam Long id) {
        ruleService.removeById(id);
        return success();
    }

    @Operation(summary = "报警记录分页")
    @GetMapping("/alarm/page")
    public R<Page<AlarmRecordEntity>> alarmPage(@RequestParam Map<String, Object> data) {
        Page<AlarmRecordEntity> page = getPage();
        IPage<AlarmRecordEntity> result = recordService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "导出报警记录 CSV")
    @GetMapping("/alarm/export")
    public void exportAlarm(@RequestParam Map<String, Object> data, HttpServletResponse response) throws IOException {
        data.put("descs", "triggerTime");
        List<AlarmRecordEntity> records = recordService.list(data);
        StringBuilder csv = new StringBuilder();
        csv.append("规则,设备,指标,级别,状态,触发值,描述,发生时间,确认人,确认时间,恢复时间,关闭人,关闭时间,关闭原因\n");
        for (AlarmRecordEntity record : records) {
            csv.append(csv(record.getRuleName())).append(',')
                    .append(csv(record.getDeviceCode())).append(',')
                    .append(csv(record.getMetric())).append(',')
                    .append(csv(record.getLevel())).append(',')
                    .append(csv(record.getStatus())).append(',')
                    .append(csv(record.getTriggerValue())).append(',')
                    .append(csv(record.getMessage())).append(',')
                    .append(csv(dt(record.getTriggerTime()))).append(',')
                    .append(csv(record.getAckName())).append(',')
                    .append(csv(dt(record.getAckTime()))).append(',')
                    .append(csv(dt(record.getRecoverTime()))).append(',')
                    .append(csv(record.getCloseName())).append(',')
                    .append(csv(dt(record.getCloseTime()))).append(',')
                    .append(csv(record.getCloseReason())).append('\n');
        }
        byte[] payload = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        response.setContentType("text/csv");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment; filename=iot-alarms.csv");
        response.setContentLength(payload.length);
        response.getOutputStream().write(payload);
    }

    @Operation(summary = "确认报警")
    @RequestMapping(value = "/alarm/ack", method = {RequestMethod.POST, RequestMethod.PUT})
    public R<Void> ackAlarm(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        AlarmRecordEntity record = requireAlarm(id);
        if (!"TRIGGERED".equals(record.getStatus())) {
            throw new BizException("当前报警状态不能确认");
        }
        AlarmRecordEntity update = new AlarmRecordEntity();
        update.setId(id);
        update.setStatus("ACKED");
        update.setAckUser(StpUtil.getLoginIdAsLong());
        update.setAckName(StpUtil.getSession().getString("username"));
        update.setAckTime(LocalDateTime.now());
        recordService.updateById(update);
        return success();
    }

    @Operation(summary = "关闭报警（误报需填原因）")
    @RequestMapping(value = "/alarm/close", method = {RequestMethod.POST, RequestMethod.PUT})
    public R<Void> closeAlarm(@RequestBody Map<String, Object> data) {
        Long id = Long.valueOf(String.valueOf(data.get("id")));
        AlarmRecordEntity record = requireAlarm(id);
        if ("CLOSED".equals(record.getStatus())) {
            return success();
        }
        String reason = data.get("reason") == null ? null : String.valueOf(data.get("reason"));
        if (reason == null || reason.isBlank()) {
            throw new BizException("关闭报警必须填写原因");
        }
        AlarmRecordEntity update = new AlarmRecordEntity();
        update.setId(id);
        update.setStatus("CLOSED");
        update.setCloseUser(StpUtil.getLoginIdAsLong());
        update.setCloseName(StpUtil.getSession().getString("username"));
        update.setCloseTime(LocalDateTime.now());
        update.setCloseReason(reason);
        recordService.updateById(update);
        return success();
    }

    @Operation(summary = "IOT 总览")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        long total = deviceService.count();
        long online = deviceService.lambdaQuery().eq(DeviceEntity::getStatus, 1).count();
        long activeAlarm = recordService.lambdaQuery()
                .in(AlarmRecordEntity::getStatus, "TRIGGERED", "ACKED").count();
        long p1Alarm = recordService.lambdaQuery()
                .in(AlarmRecordEntity::getStatus, "TRIGGERED", "ACKED")
                .eq(AlarmRecordEntity::getLevel, "P1").count();
        long todayPoints = influxService.cachedMetricCount24h();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deviceTotal", total);
        result.put("deviceOnline", online);
        result.put("onlineRate", total == 0 ? 0 : BigDecimal.valueOf(online * 100.0 / total).setScale(1, java.math.RoundingMode.HALF_UP));
        result.put("activeAlarm", activeAlarm);
        result.put("p1Alarm", p1Alarm);
        result.put("reportedPoints24h", todayPoints);
        result.put("mqttEnabled", properties.isMqttEnabled());
        return success(result);
    }

    @Operation(summary = "库区环境健康（活动 P1 环境报警）")
    @GetMapping("/area-health")
    public R<List<Map<String, Object>>> areaHealth() {
        List<AlarmRecordEntity> alarms = recordService.lambdaQuery()
                .in(AlarmRecordEntity::getStatus, "TRIGGERED", "ACKED")
                .eq(AlarmRecordEntity::getLevel, "P1")
                .list();
        if (alarms.isEmpty()) {
            return success(List.of());
        }
        List<Long> deviceIds = alarms.stream()
                .map(AlarmRecordEntity::getDeviceId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (deviceIds.isEmpty()) {
            return success(List.of());
        }
        List<DeviceEntity> devices = deviceService.lambdaQuery()
                .in(DeviceEntity::getId, deviceIds)
                .eq(DeviceEntity::getDeviceType, "ENV_SENSOR")
                .isNotNull(DeviceEntity::getAreaId)
                .list();
        Map<Long, DeviceEntity> deviceMap = new HashMap<>();
        Map<Long, String> areaNameMap = new HashMap<>();
        for (DeviceEntity device : devices) {
            deviceMap.put(device.getId(), device);
            areaNameMap.putIfAbsent(device.getAreaId(), device.getAreaName());
        }
        Map<Long, Long> alarmCounts = new LinkedHashMap<>();
        Map<Long, Set<Long>> areaDevices = new LinkedHashMap<>();
        for (AlarmRecordEntity alarm : alarms) {
            DeviceEntity device = deviceMap.get(alarm.getDeviceId());
            if (device == null) {
                continue;
            }
            alarmCounts.merge(device.getAreaId(), 1L, Long::sum);
            areaDevices.computeIfAbsent(device.getAreaId(), key -> new HashSet<>()).add(device.getId());
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : alarmCounts.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("areaId", entry.getKey());
            item.put("areaName", areaNameMap.get(entry.getKey()));
            item.put("alarmCount", entry.getValue());
            item.put("deviceCount", areaDevices.get(entry.getKey()).size());
            result.add(item);
        }
        result.sort((left, right) -> Long.compare(
                ((Number) right.get("alarmCount")).longValue(),
                ((Number) left.get("alarmCount")).longValue()));
        return success(result);
    }

    @Operation(summary = "模拟上报（开发联调用，走与 MQTT 相同入库/报警链路）")
    @PostMapping("/mock/telemetry")
    public R<Map<String, Object>> mock(@RequestBody Map<String, Object> data) {
        String deviceCode = data.get("deviceCode") == null ? null : String.valueOf(data.get("deviceCode"));
        if (deviceCode == null) {
            throw new BizException("deviceCode 不能为空");
        }
        Map<String, Double> metrics = new LinkedHashMap<>();
        Object raw = data.get("metrics");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getValue() instanceof Number number) {
                    metrics.put(String.valueOf(entry.getKey()), number.doubleValue());
                }
            }
        }
        long seq = data.get("seq") == null ? System.currentTimeMillis() : Long.parseLong(String.valueOf(data.get("seq")));
        long ts = data.get("ts") == null ? System.currentTimeMillis() : Long.parseLong(String.valueOf(data.get("ts")));
        ingestService.ingest(TenantContext.require(), deviceCode, metrics, seq, ts);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accepted", true);
        result.put("deviceCode", deviceCode);
        result.put("metrics", metrics);
        return success(result);
    }

    private AlarmRecordEntity requireAlarm(Long id) {
        AlarmRecordEntity record = recordService.getById(id);
        if (record == null) {
            throw new BizException("报警记录不存在");
        }
        return record;
    }

    private String importText(Map<?, ?> row, String key) {
        Object value = row.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private Map<String, Object> importError(int row, String deviceCode, String reason) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("row", row);
        error.put("deviceCode", deviceCode);
        error.put("reason", reason);
        return error;
    }

    private String dt(LocalDateTime value) {
        return value == null ? "" : value.toString().replace('T', ' ');
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
