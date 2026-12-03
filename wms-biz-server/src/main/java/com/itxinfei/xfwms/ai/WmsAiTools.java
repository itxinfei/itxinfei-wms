package com.itxinfei.xfwms.ai;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spring AI 工具声明层。只暴露只读查询，权限与租户校验在 {@link AiToolExecutor} 内完成。
 * 参数使用包装类型并标注 required=false，避免模型为缺失的可选条件编造值。
 */
@Component
public class WmsAiTools {

    private final AiToolExecutor executor;

    public WmsAiTools(AiToolExecutor executor) {
        this.executor = executor;
    }

    @Tool(name = "queryStock", description = "按仓库、货主、货品、批次查询库存，可只看临期批次；最多返回 50 行")
    public Map<String, Object> queryStock(
            @ToolParam(description = "仓库名称或编码，可省略", required = false) String warehouse,
            @ToolParam(description = "货主名称或编码，可省略", required = false) String owner,
            @ToolParam(description = "货品名称或编码，可省略", required = false) String goods,
            @ToolParam(description = "批次号，可省略", required = false) String batchNo,
            @ToolParam(description = "是否只看 30 天内临期批次，默认 false", required = false) Boolean expiringOnly) {
        return executor.execute("queryStock", args(
                "warehouse", warehouse, "owner", owner, "goods", goods,
                "batchNo", batchNo, "expiringOnly", expiringOnly));
    }

    @Tool(name = "queryGoods", description = "按关键词或条码查询货品档案，最多返回 20 条")
    public Map<String, Object> queryGoods(
            @ToolParam(description = "货品名称、编码或条码关键词，可省略", required = false) String keyword) {
        return executor.execute("queryGoods", args("keyword", keyword));
    }

    @Tool(name = "queryOwner", description = "按关键词查询货主档案，最多返回 20 条")
    public Map<String, Object> queryOwner(
            @ToolParam(description = "货主名称、编码或联系人关键词，可省略", required = false) String keyword) {
        return executor.execute("queryOwner", args("keyword", keyword));
    }

    @Tool(name = "queryReceipt", description = "查询入库单摘要，可按单号、状态、日期过滤，最多返回 20 条")
    public Map<String, Object> queryReceipt(
            @ToolParam(description = "入库单号，可省略", required = false) String code,
            @ToolParam(description = "入库单状态码，可省略", required = false) Integer status,
            @ToolParam(description = "创建日期 yyyy-MM-dd，可省略", required = false) String date) {
        return executor.execute("queryReceipt", args("code", code, "status", status, "date", date));
    }

    @Tool(name = "queryOutbound", description = "查询出库单摘要，可按单号、状态、日期过滤，最多返回 20 条")
    public Map<String, Object> queryOutbound(
            @ToolParam(description = "出库单号，可省略", required = false) String code,
            @ToolParam(description = "出库单状态码，可省略", required = false) Integer status,
            @ToolParam(description = "创建日期 yyyy-MM-dd，可省略", required = false) String date) {
        return executor.execute("queryOutbound", args("code", code, "status", status, "date", date));
    }

    @Tool(name = "queryStockRecord", description = "查询库存流水，时间窗最多 7 天，最多返回 30 条")
    public Map<String, Object> queryStockRecord(
            @ToolParam(description = "货品名称或编码，可省略", required = false) String goods,
            @ToolParam(description = "查询最近天数 1-7，默认 7", required = false) Integer days) {
        return executor.execute("queryStockRecord", args("goods", goods, "days", days));
    }

    @Tool(name = "queryTask", description = "查询当前待办的收货、上架、拣货、交接、盘点任务数量")
    public Map<String, Object> queryTask(
            @ToolParam(description = "仓库名称或编码，可省略", required = false) String warehouse) {
        return executor.execute("queryTask", args("warehouse", warehouse));
    }

    @Tool(name = "queryAreaUsage", description = "查询库区及库位占用率")
    public Map<String, Object> queryAreaUsage(
            @ToolParam(description = "仓库名称或编码，可省略", required = false) String warehouse) {
        return executor.execute("queryAreaUsage", args("warehouse", warehouse));
    }

    @Tool(name = "queryLocation", description = "按库位编码查询库位状态与当前库存")
    public Map<String, Object> queryLocation(
            @ToolParam(description = "库位编码，例如 LOC-A-01-03-02") String code) {
        return executor.execute("queryLocation", args("code", code));
    }

    @Tool(name = "queryAlarm", description = "查询设备报警，可按设备编码、时间窗、状态过滤，最多返回 30 条")
    public Map<String, Object> queryAlarm(
            @ToolParam(description = "设备编码，可省略", required = false) String deviceCode,
            @ToolParam(description = "查询最近天数 1-7，默认 1", required = false) Integer days,
            @ToolParam(description = "报警状态 TRIGGERED/ACKED/RECOVERED/CLOSED，可省略", required = false) String status) {
        return executor.execute("queryAlarm", args("deviceCode", deviceCode, "days", days, "status", status));
    }

    @Tool(name = "queryHomeSum", description = "查询今日入库、出库、库存与任务汇总指标")
    public Map<String, Object> queryHomeSum(
            @ToolParam(description = "统计日期 yyyy-MM-dd，可省略，默认今天", required = false) String date) {
        return executor.execute("queryHomeSum", args("date", date));
    }

    @Tool(name = "recommendLocation", description = "按货品与数量推荐空闲库位，只读计算不写库，最终需人工确认")
    public Map<String, Object> recommendLocation(
            @ToolParam(description = "货品 ID，可省略", required = false) Integer goodsId,
            @ToolParam(description = "计划上架数量，可省略", required = false) Integer quantity,
            @ToolParam(description = "货主 ID，可省略", required = false) Integer ownerId) {
        return executor.execute("recommendLocation",
                args("goodsId", goodsId, "quantity", quantity, "ownerId", ownerId));
    }

    private Map<String, Object> args(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            if (pairs[i + 1] != null) {
                map.put(String.valueOf(pairs[i]), pairs[i + 1]);
            }
        }
        return map;
    }
}
