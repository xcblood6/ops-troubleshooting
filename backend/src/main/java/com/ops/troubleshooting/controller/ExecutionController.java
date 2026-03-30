package com.ops.troubleshooting.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ops.troubleshooting.dto.ApiResponse;
import com.ops.troubleshooting.dto.ExecutionDTO;
import com.ops.troubleshooting.dto.ExecutionRequest;
import com.ops.troubleshooting.entity.FlowExecution;
import com.ops.troubleshooting.entity.NodeExecution;
import com.ops.troubleshooting.repository.FlowExecutionRepository;
import com.ops.troubleshooting.repository.NodeExecutionRepository;
import com.ops.troubleshooting.service.ExecutionEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/executions")
@RequiredArgsConstructor
public class ExecutionController {

    private final ExecutionEngine executionEngine;
    private final FlowExecutionRepository executionRepository;
    private final NodeExecutionRepository nodeExecutionRepository;

    @PostMapping
    public ApiResponse<Long> startExecution(@RequestBody ExecutionRequest request) {
        Long executionId = executionEngine.startExecution(request);
        return ApiResponse.success(executionId);
    }

    @GetMapping("/{id}")
    public ApiResponse<ExecutionDTO> getById(@PathVariable Long id) {
        FlowExecution execution = executionRepository.selectById(id);
        if (execution == null) {
            return ApiResponse.error(404, "Execution not found");
        }

        ExecutionDTO dto = toDTO(execution);

        // Load node executions
        List<NodeExecution> nodeExecutions = nodeExecutionRepository.findByExecutionId(id);
        dto.setNodeExecutions(nodeExecutions.stream()
                .map(this::toNodeExecutionDTO)
                .collect(Collectors.toList()));

        return ApiResponse.success(dto);
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Void> cancelExecution(@PathVariable Long id) {
        boolean success = executionEngine.cancelExecution(id);
        return success ? ApiResponse.success() : ApiResponse.error(400, "Cannot cancel execution");
    }

    @GetMapping
    public ApiResponse<Page<ExecutionDTO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long templateId,
            @RequestParam(required = false) String status) {

        Page<FlowExecution> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<FlowExecution> wrapper = new LambdaQueryWrapper<>();

        if (templateId != null) {
            wrapper.eq(FlowExecution::getTemplateId, templateId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(FlowExecution::getStatus, status);
        }
        wrapper.orderByDesc(FlowExecution::getCreateTime);

        Page<FlowExecution> result = executionRepository.selectPage(pageParam, wrapper);

        Page<ExecutionDTO> dtoPage = new Page<>();
        dtoPage.setCurrent(result.getCurrent());
        dtoPage.setSize(result.getSize());
        dtoPage.setTotal(result.getTotal());
        dtoPage.setRecords(result.getRecords().stream()
                .map(this::toDTO)
                .collect(Collectors.toList()));

        return ApiResponse.success(dtoPage);
    }

    @GetMapping("/{id}/nodes")
    public ApiResponse<List<ExecutionDTO.NodeExecutionDTO>> getNodeExecutions(@PathVariable Long id) {
        List<NodeExecution> nodeExecutions = nodeExecutionRepository.findByExecutionId(id);
        return ApiResponse.success(nodeExecutions.stream()
                .map(this::toNodeExecutionDTO)
                .collect(Collectors.toList()));
    }

    @SuppressWarnings("unchecked")
    private ExecutionDTO toDTO(FlowExecution execution) {
        ExecutionDTO dto = new ExecutionDTO();
        dto.setId(execution.getId());
        dto.setTemplateId(execution.getTemplateId());
        dto.setTemplateName(execution.getTemplateName());
        dto.setStatus(execution.getStatus());
        dto.setTimeRangeStart(execution.getTimeRangeStart());
        dto.setTimeRangeEnd(execution.getTimeRangeEnd());
        if (execution.getInputParams() instanceof Map) {
            dto.setInputParams((Map<String, Object>) execution.getInputParams());
        }
        dto.setStartTime(execution.getStartTime());
        dto.setEndTime(execution.getEndTime());
        dto.setErrorMessage(execution.getErrorMessage());
        return dto;
    }

    private ExecutionDTO.NodeExecutionDTO toNodeExecutionDTO(NodeExecution nodeExecution) {
        ExecutionDTO.NodeExecutionDTO dto = new ExecutionDTO.NodeExecutionDTO();
        dto.setId(nodeExecution.getId());
        dto.setNodeId(nodeExecution.getNodeId());
        dto.setNodeKey(nodeExecution.getNodeKey());
        dto.setNodeName(nodeExecution.getNodeName());
        dto.setNodeType(nodeExecution.getNodeType());
        dto.setExperience(nodeExecution.getExperience());
        dto.setStatus(nodeExecution.getStatus());
        dto.setResultData(nodeExecution.getResultData());
        dto.setErrorMessage(nodeExecution.getErrorMessage());
        dto.setStartTime(nodeExecution.getStartTime());
        dto.setEndTime(nodeExecution.getEndTime());
        return dto;
    }
}
