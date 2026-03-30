package com.ops.troubleshooting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "flow_template", autoResultMap = true)
public class FlowTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String category;

    private String problemSymptom;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object graphData;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
