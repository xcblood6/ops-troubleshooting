package com.ops.troubleshooting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.troubleshooting.dto.ExecutionRequest;
import com.ops.troubleshooting.dto.NodeResultDTO;
import com.ops.troubleshooting.entity.FlowExecution;
import com.ops.troubleshooting.entity.FlowNode;
import com.ops.troubleshooting.entity.FlowTemplate;
import com.ops.troubleshooting.entity.NodeExecution;
import com.ops.troubleshooting.integration.ApiClient;
import com.ops.troubleshooting.integration.ApiClientFactory;
import com.ops.troubleshooting.repository.FlowExecutionRepository;
import com.ops.troubleshooting.repository.FlowNodeRepository;
import com.ops.troubleshooting.repository.FlowTemplateRepository;
import com.ops.troubleshooting.repository.NodeExecutionRepository;
import com.ops.troubleshooting.websocket.ExecutionWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionEngine {

    private final FlowTemplateRepository templateRepository;
    private final FlowNodeRepository nodeRepository;
    private final FlowExecutionRepository executionRepository;
    private final NodeExecutionRepository nodeExecutionRepository;
    private final ApiClientFactory apiClientFactory;
    private final ExecutionWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    // Track running executions
    private final ConcurrentHashMap<Long, Boolean> runningExecutions = new ConcurrentHashMap<>();

    public Long startExecution(ExecutionRequest request) {
        // Load template
        FlowTemplate template = templateRepository.selectById(request.getTemplateId());
        if (template == null) {
            throw new IllegalArgumentException("Template not found: " + request.getTemplateId());
        }

        // Load all nodes for this template
        List<FlowNode> nodes = nodeRepository.findByTemplateId(template.getId());

        // Create execution record
        FlowExecution execution = new FlowExecution();
        execution.setTemplateId(template.getId());
        execution.setTemplateName(template.getName());
        execution.setStatus("RUNNING");
        execution.setTimeRangeStart(request.getTimeRangeStart());
        execution.setTimeRangeEnd(request.getTimeRangeEnd());
        execution.setInputParams(request.getInputParams());
        execution.setStartTime(LocalDateTime.now());

        executionRepository.insert(execution);
        runningExecutions.put(execution.getId(), true);

        // Create node execution records
        Map<String, FlowNode> nodeMap = new HashMap<>();
        for (FlowNode node : nodes) {
            nodeMap.put(node.getNodeKey(), node);

            NodeExecution nodeExecution = new NodeExecution();
            nodeExecution.setExecutionId(execution.getId());
            nodeExecution.setNodeId(node.getId());
            nodeExecution.setNodeKey(node.getNodeKey());
            nodeExecution.setNodeName(node.getName());
            nodeExecution.setNodeType(node.getNodeType());
            nodeExecution.setExperience(node.getExperience());
            nodeExecution.setStatus("PENDING");
            nodeExecutionRepository.insert(nodeExecution);
        }

        // Start async execution
        executeFlowAsync(execution.getId(), nodes, request);

        return execution.getId();
    }

    @Async
    protected void executeFlowAsync(Long executionId, List<FlowNode> nodes, ExecutionRequest request) {
        try {
            Map<String, FlowNode> nodeMap = new HashMap<>();
            Map<String, NodeExecution> nodeExecutionMap = new HashMap<>();

            // Load node executions
            List<NodeExecution> nodeExecutions = nodeExecutionRepository.findByExecutionId(executionId);
            for (NodeExecution ne : nodeExecutions) {
                nodeExecutionMap.put(ne.getNodeKey(), ne);
            }

            for (FlowNode node : nodes) {
                nodeMap.put(node.getNodeKey(), node);
            }

            // Find start node
            FlowNode startNode = nodes.stream()
                    .filter(n -> "START".equals(n.getNodeType()))
                    .findFirst()
                    .orElse(null);

            if (startNode != null) {
                executeNode(executionId, startNode, nodeMap, nodeExecutionMap, request);
            } else {
                completeExecution(executionId, "SUCCESS");
            }

        } catch (Exception e) {
            log.error("Execution failed", e);
            updateExecutionStatus(executionId, "FAILED", e.getMessage());
        }
    }

    protected void executeNode(Long executionId, FlowNode node,
            Map<String, FlowNode> nodeMap,
            Map<String, NodeExecution> nodeExecutionMap,
            ExecutionRequest request) {

        NodeExecution nodeExecution = nodeExecutionMap.get(node.getNodeKey());
        if (nodeExecution == null) {
            return;
        }

        // Update node status to RUNNING
        nodeExecution.setStatus("RUNNING");
        nodeExecution.setStartTime(LocalDateTime.now());
        nodeExecutionRepository.updateById(nodeExecution);

        // Push WebSocket update
        webSocketHandler.sendNodeStatus(executionId,
                NodeResultDTO.builder()
                        .nodeKey(node.getNodeKey())
                        .nodeName(node.getName())
                        .status("RUNNING")
                        .build());

        try {
            Object resultData = null;

            switch (node.getNodeType()) {
                case "START":
                    // Just move to next
                    break;
                case "END":
                    // Execution completed
                    completeExecution(executionId, "SUCCESS");
                    return;
                case "TASK":
                    resultData = executeTaskNode(node, request);
                    break;
                case "CONDITION":
                    resultData = evaluateCondition(node, request, nodeExecutionMap);
                    break;
            }

            // Update node status
            nodeExecution.setStatus("SUCCESS");
            nodeExecution.setResultData(resultData);
            nodeExecution.setEndTime(LocalDateTime.now());
            nodeExecutionRepository.updateById(nodeExecution);

            // Push WebSocket update
            webSocketHandler.sendNodeStatus(executionId,
                    NodeResultDTO.builder()
                        .nodeKey(node.getNodeKey())
                        .nodeName(node.getName())
                        .status("SUCCESS")
                        .resultData(resultData)
                        .executionId(executionId)
                        .build());

            // Find next node
            FlowNode nextNode = findNextNode(node, resultData, nodeMap);
            if (nextNode != null) {
                executeNode(executionId, nextNode, nodeMap, nodeExecutionMap, request);
            }

        } catch (Exception e) {
            log.error("Node execution failed: {}", node.getNodeKey(), e);

            nodeExecution.setStatus("FAILED");
            nodeExecution.setErrorMessage(e.getMessage());
            nodeExecution.setEndTime(LocalDateTime.now());
            nodeExecutionRepository.updateById(nodeExecution);

            webSocketHandler.sendNodeStatus(executionId,
                    NodeResultDTO.builder()
                        .nodeKey(node.getNodeKey())
                        .nodeName(node.getName())
                        .status("FAILED")
                        .errorMessage(e.getMessage())
                        .executionId(executionId)
                        .build());

            completeExecution(executionId, "FAILED", e.getMessage());
        }
    }

    protected Object executeTaskNode(FlowNode node, ExecutionRequest request) {
        if (node.getDataSource() == null || node.getApiConfig() == null) {
            Map<String, Object> noDataSourceResult = new HashMap<>();
            noDataSourceResult.put("message", "No data source configured");
            return noDataSourceResult;
        }

        ApiClient client = apiClientFactory.getClient(node.getDataSource());
        if (client == null) {
            throw new IllegalStateException("No API client for data source: " + node.getDataSource());
        }

        // Build context for variable resolution
        Map<String, Object> context = new HashMap<>();
        context.put("startTime", request.getTimeRangeStart());
        context.put("endTime", request.getTimeRangeEnd());

        if (request.getInputParams() != null) {
            context.putAll(request.getInputParams());
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> apiConfig = objectMapper.convertValue(node.getApiConfig(), Map.class);
        return client.executeQuery(apiConfig, context);
    }

    protected Object evaluateCondition(FlowNode node, ExecutionRequest request,
            Map<String, NodeExecution> nodeExecutionMap) {
        if (node.getConditionConfig() == null) {
            throw new IllegalStateException("No condition config");
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> conditionConfig = objectMapper.convertValue(node.getConditionConfig(), Map.class);

        String expression = (String) conditionConfig.get("expression");
        if (expression == null) {
            throw new IllegalArgumentException("No expression in condition config");
        }

        // Build context with node results
        Map<String, Object> context = new HashMap<>();
        context.put("startTime", request.getTimeRangeStart());
        context.put("endTime", request.getTimeRangeEnd());

        if (request.getInputParams() != null) {
            context.putAll(request.getInputParams());
        }

        // Add node execution results to context
        for (Map.Entry<String, NodeExecution> entry : nodeExecutionMap.entrySet()) {
            context.put(entry.getKey(), entry.getValue().getResultData());
        }

        // Simple expression evaluation (in real implementation, use a proper expression evaluator)
        // For now, return simple evaluation
        try {
            return ExpressionEvaluator.evaluate(expression, context);
        } catch (Exception e) {
            log.error("Expression evaluation failed: {}", expression, e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("error", e.getMessage());
            return errorResult;
        }
    }

    @SuppressWarnings("unchecked")
    protected FlowNode findNextNode(FlowNode currentNode, Object resultData,
            Map<String, FlowNode> nodeMap) {
        // For condition node, check condition result
        if ("CONDITION".equals(currentNode.getNodeType())) {
            Map<String, Object> conditionConfig = objectMapper.convertValue(currentNode.getConditionConfig(), Map.class);
            String expression = (String) conditionConfig.get("expression");
            String trueTarget = (String) conditionConfig.get("trueTarget");
            String falseTarget = (String) conditionConfig.get("falseTarget");

            Map<String, Object> context = new HashMap<>();
            if (resultData instanceof Map) {
                context = (Map<String, Object>) resultData;
            }
            Boolean conditionResult = ExpressionEvaluator.evaluateAsBoolean(expression, context);

            String targetKey = conditionResult ? trueTarget : falseTarget;
            return nodeMap.get(targetKey);
        }

        return null;
    }

    protected void completeExecution(Long executionId, String status, String errorMessage) {
        runningExecutions.remove(executionId);

        FlowExecution execution = executionRepository.selectById(executionId);
        if (execution != null) {
            execution.setStatus(status);
            execution.setErrorMessage(errorMessage);
            execution.setEndTime(LocalDateTime.now());
            executionRepository.updateById(execution);
        }

        webSocketHandler.sendExecutionComplete(executionId, status);
    }

    public boolean cancelExecution(Long executionId) {
        if (!runningExecutions.containsKey(executionId)) {
            return false;
        }

        runningExecutions.remove(executionId);

        FlowExecution execution = executionRepository.selectById(executionId);
        if (execution != null) {
            execution.setStatus("CANCELLED");
            execution.setEndTime(LocalDateTime.now());
            executionRepository.updateById(execution);
        }

        webSocketHandler.sendExecutionComplete(executionId, "CANCELLED");
        return true;
    }

    protected void updateExecutionStatus(Long executionId, String status, String errorMessage) {
        FlowExecution execution = executionRepository.selectById(executionId);
        if (execution != null) {
            execution.setStatus(status);
            execution.setErrorMessage(errorMessage);
            execution.setEndTime(LocalDateTime.now());
            executionRepository.updateById(execution);
        }
    }

    protected void completeExecution(Long executionId, String status) {
        completeExecution(executionId, status, null);
    }
}
