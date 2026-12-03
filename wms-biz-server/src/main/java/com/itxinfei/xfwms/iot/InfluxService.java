package com.itxinfei.xfwms.iot;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.itxinfei.xfwms.config.IotProperties;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * InfluxDB 3 Core HTTP 适配：line protocol 写入 + SQL 查询。
 * 开发环境 3.12.1 无认证，生产可加 token 环境变量。
 */
@Slf4j
@Service
public class InfluxService {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_BATCH_SIZE = 5000;
    private static final int MAX_BUFFER = 200_000;

    private final IotProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();
    private final Queue<String> writeBuffer = new ConcurrentLinkedQueue<>();
    private final AtomicInteger pending = new AtomicInteger();
    private final AtomicLong dropped = new AtomicLong();
    private volatile long metricCount24h;
    private final ExecutorService flushExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "influx-writer");
        thread.setDaemon(true);
        return thread;
    });

    public InfluxService(IotProperties properties) {
        this.properties = properties;
    }

    public void writeMetric(Long tenantId, Long deviceId, String deviceType, String metric, double value, long seq, long timestampMs) {
        String line = "device_metric,tenant_id=" + tenantId
                + ",device_id=" + deviceId
                + ",device_type=" + escapeTag(deviceType == null ? "OTHER" : deviceType)
                + ",metric=" + escapeTag(metric)
                + " value=" + value + ",seq=" + seq + "i " + timestampMs;
        if (pending.get() >= MAX_BUFFER) {
            dropped.incrementAndGet();
            return;
        }
        writeBuffer.add(line);
        if (pending.incrementAndGet() >= BATCH_SIZE) {
            flushExecutor.submit(this::flush);
        }
    }

    @Scheduled(fixedDelay = 1000L)
    public void scheduledFlush() {
        if (pending.get() > 0) {
            flushExecutor.submit(this::flush);
        }
    }

    @Scheduled(fixedDelay = 60_000L, initialDelay = 5_000L)
    public void refreshMetricCount24h() {
        metricCount24h = countMetric("24 hours");
    }

    public long cachedMetricCount24h() {
        return metricCount24h;
    }

    private void flush() {
        if (pending.get() <= 0) {
            return;
        }
        StringBuilder body = new StringBuilder();
        int count = 0;
        while (count < MAX_BATCH_SIZE) {
            String line = writeBuffer.poll();
            if (line == null) {
                break;
            }
            if (count > 0) {
                body.append('\n');
            }
            body.append(line);
            count++;
        }
        if (count == 0) {
            return;
        }
        pending.addAndGet(-count);
        String url = properties.getInfluxUrl() + "/api/v3/write_lp?db="
                + URLEncoder.encode(properties.getInfluxDb(), StandardCharsets.UTF_8) + "&precision=millisecond";
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "text/plain")
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 300) {
                    return;
                }
                log.warn("Influx 批量写入失败 status={} body={}", response.statusCode(), response.body());
            } catch (Exception e) {
                log.warn("Influx 批量写入异常 attempt={}: {}", attempt, e.getMessage());
            }
            try {
                Thread.sleep(200L * attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        log.warn("Influx 批量写入最终失败，丢弃 {} 条", count);
        dropped.addAndGet(count);
    }

    @PreDestroy
    public void shutdown() {
        flush();
        flushExecutor.shutdown();
    }

    public boolean ping() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getInfluxUrl() + "/health"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode() < 300;
        } catch (Exception e) {
            return false;
        }
    }

    public List<Map<String, Object>> queryMetric(Long deviceId, String metric, String range, int maxPoints) {
        String sql = "SELECT time, metric, value FROM device_metric WHERE device_id = " + deviceId
                + (metric == null || metric.isBlank() ? "" : " AND metric = '" + metric.replace("'", "") + "'")
                + " AND time >= now() - interval '" + safeRange(range) + "' ORDER BY time";
        String body = JSONUtil.createObj().set("db", properties.getInfluxDb()).set("q", sql).set("format", "json").toString();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getInfluxUrl() + "/api/v3/query_sql"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("Influx 查询失败 status={} body={}", response.statusCode(), response.body());
                return List.of();
            }
            JSONArray array = JSONUtil.parseArray(response.body());
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Object item : array) {
                JSONObject object = (JSONObject) item;
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("time", object.getStr("time"));
                row.put("metric", object.getStr("metric"));
                row.put("value", object.getDouble("value"));
                rows.add(row);
            }
            return downsample(rows, maxPoints);
        } catch (Exception e) {
            log.warn("Influx 查询异常: {}", e.getMessage());
            return List.of();
        }
    }

    public long countMetric(String range) {
        String sql = "SELECT count(*) AS cnt FROM device_metric WHERE time >= now() - interval '" + safeRange(range) + "'";
        String body = JSONUtil.createObj().set("db", properties.getInfluxDb()).set("q", sql).set("format", "json").toString();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getInfluxUrl() + "/api/v3/query_sql"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                return 0;
            }
            JSONArray array = JSONUtil.parseArray(response.body());
            if (array.isEmpty()) {
                return 0;
            }
            return ((JSONObject) array.get(0)).getLong("cnt", 0L);
        } catch (Exception e) {
            return 0;
        }
    }

    private List<Map<String, Object>> downsample(List<Map<String, Object>> rows, int maxPoints) {
        if (rows.size() <= maxPoints || maxPoints <= 0) {
            return rows;
        }
        int step = (int) Math.ceil((double) rows.size() / maxPoints);
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i += step) {
            double sum = 0;
            int count = 0;
            Map<String, Object> last = rows.get(i);
            for (int j = i; j < Math.min(i + step, rows.size()); j++) {
                Object value = rows.get(j).get("value");
                if (value instanceof Number number) {
                    sum += number.doubleValue();
                    count++;
                }
                last = rows.get(j);
            }
            Map<String, Object> point = new LinkedHashMap<>(last);
            if (count > 0) {
                point.put("value", Math.round(sum / count * 1000) / 1000.0);
            }
            result.add(point);
        }
        return result;
    }

    private String safeRange(String range) {
        if (range == null || range.isBlank()) {
            return "24 hours";
        }
        String normalized = range.trim().toLowerCase();
        if (normalized.matches("^[0-9]{1,3} (hour|hours|day|days|minute|minutes)$")) {
            return normalized;
        }
        return "24 hours";
    }

    private String escapeTag(String value) {
        return value == null ? "" : value.replace(" ", "\\ ").replace(",", "\\,").replace("=", "\\=");
    }
}
