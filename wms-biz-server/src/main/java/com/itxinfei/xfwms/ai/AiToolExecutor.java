package com.itxinfei.xfwms.ai;

import java.util.Map;

/**
 * AI 工具执行边界。模型只能通过这里取数，写操作永远不暴露为工具。
 */
public interface AiToolExecutor {

    Map<String, Object> execute(String toolName, Map<String, Object> args);

    /**
     * 模型没有主动调用工具时的确定性兜底取数，保证回答里的数字有出处。
     */
    Map<String, Object> buildToolData(String question);
}
