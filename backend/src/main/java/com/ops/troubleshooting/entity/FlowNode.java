package com.ops.troubleshooting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "flow_node", autoResultMap = true)
public class FlowNode {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long templateId;

    private String nodeKey;

    private String nodeType;

    private String name;

    private String description;

    private String dataSource;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object apiConfig;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object conditionConfig;

    private String experience;

    private Integer positionX;

    private Integer positionY;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
