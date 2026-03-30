package com.ops.troubleshooting.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TemplateDTO {

    private Long id;

    private String name;

    private String description;

    private String category;

    private String problemSymptom;

    private Object graphData;

    private Integer status;

    private List<NodeDTO> nodes;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @Data
    public static class NodeDTO {
        private Long id;
        private String nodeKey;
        private String nodeType;
        private String name;
        private String description;
        private String dataSource;
        private Object apiConfig;
        private Object conditionConfig;
        private String experience;
        private Integer positionX;
        private Integer positionY;
    }
}
