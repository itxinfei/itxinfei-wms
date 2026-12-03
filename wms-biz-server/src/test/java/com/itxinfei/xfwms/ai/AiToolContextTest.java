package com.itxinfei.xfwms.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiToolContextTest {

    @Test
    void recordsToolCallsSourcesAndData() {
        AiToolContext.begin();
        AiToolContext.record("queryStock", Map.of("source", "库存查询", "data", Map.of("count", 1)));
        AiToolContext.record("queryStock", Map.of("source", "库存查询", "data", Map.of("count", 2)));
        AiToolContext.record("queryHomeSum", Map.of("source", "运营汇总", "data", Map.of("stockTotal", 5)));

        AiToolContext.Snapshot snapshot = AiToolContext.finish();

        assertEquals(List.of("queryStock", "queryStock", "queryHomeSum"), snapshot.toolCalls());
        assertEquals(List.of("库存查询", "运营汇总"), snapshot.sources());
        assertEquals(Map.of("queryStock", Map.of("count", 2), "queryHomeSum", Map.of("stockTotal", 5)),
                snapshot.data());
    }

    @Test
    void finishWithoutBeginReturnsEmptySnapshot() {
        AiToolContext.Snapshot snapshot = AiToolContext.finish();

        assertTrue(snapshot.toolCalls().isEmpty());
        assertTrue(snapshot.sources().isEmpty());
        assertTrue(snapshot.data().isEmpty());
    }
}
