package com.ops.troubleshooting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "node_execution", autoResultMap = true)
public class NodeExecution {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long executionId;

    private Long nodeId;

    private String nodeKey;

    private String nodeName;

    private String nodeType;

    private String experience;

    private String status;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object resultData;

    private String errorMessage;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime createTime;
}
