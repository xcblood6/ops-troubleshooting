package com.ops.troubleshooting.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.troubleshooting.dto.NodeResultDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class ExecutionWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public ExecutionWebSocketHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String executionId = extractExecutionId(session);
        if (executionId != null) {
            sessions.put(Long.parseLong(executionId), session);
        }
        log.info("WebSocket connection established: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // Handle incoming messages if needed
        log.debug("Received message: {}", message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String executionId = extractExecutionId(session);
        if (executionId != null) {
            sessions.remove(Long.parseLong(executionId));
        }
        log.info("WebSocket connection closed: {}", session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket transport error: {}", session.getId(), exception);
    }

    public void registerSession(Long executionId, WebSocketSession session) {
        sessions.put(executionId, session);
        log.info("Registered WebSocket session for execution: {}", executionId);
    }

    public void sendNodeStatus(Long executionId, NodeResultDTO result) {
        WebSocketSession session = sessions.get(executionId);
        if (session != null && session.isOpen()) {
            try {
                Map<String, Object> message = new HashMap<>();
                message.put("type", "NODE_STATUS_CHANGE");
                message.put("data", result);
                String json = objectMapper.writeValueAsString(message);
                session.sendMessage(new TextMessage(json));
                log.debug("Sent node status update for execution: {}", executionId);
            } catch (IOException e) {
                log.error("Failed to send WebSocket message", e);
            }
        }
    }

    public void sendExecutionComplete(Long executionId, String status) {
        WebSocketSession session = sessions.get(executionId);
        if (session != null && session.isOpen()) {
            try {
                Map<String, Object> data = new HashMap<>();
                data.put("status", status);

                Map<String, Object> message = new HashMap<>();
                message.put("type", "EXECUTION_COMPLETE");
                message.put("data", data);

                String json = objectMapper.writeValueAsString(message);
                session.sendMessage(new TextMessage(json));
            } catch (IOException e) {
                log.error("Failed to send execution complete message", e);
            }
        }
    }

    private String extractExecutionId(WebSocketSession session) {
        if (session.getUri() == null) {
            return null;
        }
        String path = session.getUri().getPath();
        String[] parts = path.split("/");
        for (String part : parts) {
            if (part.matches("\\d+")) {
                return part;
            }
        }
        return null;
    }
}
