package com.ops.troubleshooting.dto;

import lombok.Data;

import java.util.List;

@Data
public class TemplateCreateRequest {

    private String name;

    private String description;

    private String category;

    private String problemSymptom;

    private Object graphData;

    private List<NodeRequest> nodes;

    @Data
    public static class NodeRequest {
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
