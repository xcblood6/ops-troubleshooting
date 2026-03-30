package com.ops.troubleshooting.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class ExecutionDTO {

    private Long id;

    private Long templateId;

    private String templateName;

    private String status;

    private LocalDateTime timeRangeStart;

    private LocalDateTime timeRangeEnd;

    private Map<String, Object> inputParams;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String errorMessage;

    private List<NodeExecutionDTO> nodeExecutions;

    @Data
    public static class NodeExecutionDTO {
        private Long id;
        private Long nodeId;
        private String nodeKey;
        private String nodeName;
        private String nodeType;
        private String experience;
        private String status;
        private Object resultData;
        private String errorMessage;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
    }
}
