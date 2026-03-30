package com.ops.troubleshooting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "external_system", autoResultMap = true)
public class ExternalSystem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    private String baseUrl;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object authConfig;

    private String description;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
