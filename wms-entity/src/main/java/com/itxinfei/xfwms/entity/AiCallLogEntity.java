package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("ai_call_log")
public class AiCallLogEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("user_id") private Long userId;
    @TableField("scene") private String scene;
    @TableField("question") private String question;
    @TableField("tool_calls") private String toolCalls;
    @TableField("answer_summary") private String answerSummary;
    @TableField("prompt_tokens") private Integer promptTokens;
    @TableField("completion_tokens") private Integer completionTokens;
    @TableField("cost_ms") private Integer costMs;
    @TableField("status") private String status;
    @TableField("trace_id") private String traceId;
}
