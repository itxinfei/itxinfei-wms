package com.itxinfei.xfwms.ai;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WmsAiToolsTest {

    @Test
    void dropsNullOptionalArgumentsBeforeExecuting() {
        CapturingExecutor executor = new CapturingExecutor();
        WmsAiTools tools = new WmsAiTools(executor);

        tools.queryStock(null, null, "矿泉水", null, true);

        assertEquals("queryStock", executor.toolName);
        assertEquals(Map.of("goods", "矿泉水", "expiringOnly", true), executor.args);
    }

    @Test
    void passesRequiredLocationCode() {
        CapturingExecutor executor = new CapturingExecutor();
        WmsAiTools tools = new WmsAiTools(executor);

        tools.queryLocation("LOC-A-01-03-02");

        assertEquals("queryLocation", executor.toolName);
        assertEquals(Map.of("code", "LOC-A-01-03-02"), executor.args);
    }

    private static final class CapturingExecutor implements AiToolExecutor {
        private String toolName;
        private Map<String, Object> args;

        @Override
        public Map<String, Object> execute(String toolName, Map<String, Object> args) {
            this.toolName = toolName;
            this.args = args;
            return Map.of("data", List.of());
        }

        @Override
        public Map<String, Object> buildToolData(String question) {
            return Map.of("data", new ArrayList<>());
        }
    }
}
