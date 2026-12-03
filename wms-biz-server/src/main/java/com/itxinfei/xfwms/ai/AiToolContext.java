package com.itxinfei.xfwms.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一次问答内的工具调用上下文。同步 ChatClient 的 ToolCallingAdvisor 在当前线程执行工具，
 * 工具执行器把来源和结构化数据记在这里，供审计、前端展示和“无工具兜底”判断。
 */
public final class AiToolContext {

    private static final ThreadLocal<State> CURRENT = new ThreadLocal<>();

    private AiToolContext() {
    }

    public static void begin() {
        CURRENT.set(new State());
    }

    public static void record(String toolName, Map<String, Object> result) {
        State state = CURRENT.get();
        if (state == null || toolName == null || toolName.isBlank() || result == null) {
            return;
        }
        state.toolCalls.add(toolName);
        Object source = result.get("source");
        if (source != null) {
            String text = String.valueOf(source);
            if (!text.isBlank() && !state.sources.contains(text)) {
                state.sources.add(text);
            }
        }
        Object data = result.get("data");
        if (data != null) {
            state.data.put(toolName, data);
        }
    }

    public static Snapshot finish() {
        State state = CURRENT.get();
        CURRENT.remove();
        if (state == null) {
            return new Snapshot(List.of(), List.of(), Map.of());
        }
        return new Snapshot(List.copyOf(state.toolCalls), List.copyOf(state.sources),
                new LinkedHashMap<>(state.data));
    }

    public record Snapshot(List<String> toolCalls, List<String> sources, Map<String, Object> data) {
    }

    private static final class State {
        private final List<String> toolCalls = new ArrayList<>();
        private final List<String> sources = new ArrayList<>();
        private final Map<String, Object> data = new LinkedHashMap<>();
    }
}
