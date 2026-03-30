package com.ops.troubleshooting.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class ExecutionRequest {

    private Long templateId;

    private LocalDateTime timeRangeStart;

    private LocalDateTime timeRangeEnd;

    private Map<String, Object> inputParams;
}
