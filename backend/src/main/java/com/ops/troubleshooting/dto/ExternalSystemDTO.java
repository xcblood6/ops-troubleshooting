package com.ops.troubleshooting.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExternalSystemDTO {

    private Long id;

    private String name;

    private String type;

    private String baseUrl;

    private Object authConfig;

    private String description;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
