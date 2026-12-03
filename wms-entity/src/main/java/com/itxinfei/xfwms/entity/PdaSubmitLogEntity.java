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
@TableName("wms_pda_submit_log")
public class PdaSubmitLogEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("client_seq") private String clientSeq;
    @TableField("task_type") private String taskType;
    @TableField("task_id") private Long taskId;
    @TableField("result_json") private String resultJson;
}
