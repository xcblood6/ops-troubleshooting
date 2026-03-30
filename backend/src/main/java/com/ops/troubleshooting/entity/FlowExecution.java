package com.ops.troubleshooting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "flow_execution", autoResultMap = true)
public class FlowExecution {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long templateId;

    private String templateName;

    private String status;

    private LocalDateTime timeRangeStart;

    private LocalDateTime timeRangeEnd;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object inputParams;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String errorMessage;

    private LocalDateTime createTime;
}
