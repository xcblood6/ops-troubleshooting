package com.ops.troubleshooting.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PrometheusClient implements ApiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Object executeQuery(Map<String, Object> config, Map<String, Object> context) {
        String baseUrl = resolveVariables((String) config.get("endpoint"), context);
        String path = resolveVariables((String) config.get("path"), context);
        String method = (String) config.getOrDefault("method", "GET");

        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) config.get("params");
        if (params == null) {
            params = new HashMap<>();
        }

        // Resolve variables in params
        Map<String, String> resolvedParams = new HashMap<>();
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String value = String.valueOf(entry.getValue());
            resolvedParams.put(entry.getKey(), resolveVariables(value, context));
        }

        try {
            String url = baseUrl + path;
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);

            if ("GET".equalsIgnoreCase(method)) {
                for (Map.Entry<String, String> entry : resolvedParams.entrySet()) {
                    builder.queryParam(entry.getKey(), entry.getValue());
                }
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            log.info("Executing Prometheus query: {}", builder.toUriString());
            ResponseEntity<String> response = restTemplate.exchange(
                    builder.toUriString(),
                    HttpMethod.GET,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());

                String resultPath = (String) config.get("resultPath");
                if (resultPath != null) {
                    return extractByPath(root, resultPath);
                }

                return objectMapper.convertValue(root, Map.class);
            }

            return null;
        } catch (Exception e) {
            log.error("Failed to execute Prometheus query", e);
            throw new RuntimeException("Prometheus query failed: " + e.getMessage(), e);
        }
    }

    private String resolveVariables(String template, Map<String, Object> context) {
        if (template == null) {
            return null;
        }

        String result = template;

        // Handle built-in variables
        if (context.containsKey("startTime") && context.get("startTime") instanceof LocalDateTime) {
            LocalDateTime startTime = (LocalDateTime) context.get("startTime");
            result = result.replace("${startTime}", startTime.format(DateTimeFormatter.ISO_DATE_TIME));
        }

        if (context.containsKey("endTime") && context.get("endTime") instanceof LocalDateTime) {
            LocalDateTime endTime = (LocalDateTime) context.get("endTime");
            result = result.replace("${endTime}", endTime.format(DateTimeFormatter.ISO_DATE_TIME));
        }

        // Handle input parameters
        @SuppressWarnings("unchecked")
        Map<String, Object> inputParams = (Map<String, Object>) context.get("inputParams");
        if (inputParams != null) {
            for (Map.Entry<String, Object> entry : inputParams.entrySet()) {
                result = result.replace("${" + entry.getKey() + "}", String.valueOf(entry.getValue()));
            }
        }

        // Handle Prometheus base URL
        if (context.containsKey("prometheus.baseUrl")) {
            result = result.replace("${prometheus.baseUrl}", String.valueOf(context.get("prometheus.baseUrl")));
        }

        return result;
    }

    private Object extractByPath(JsonNode root, String path) {
        // Simple JSONPath-like extraction
        // Supports $.data.result format
        if (path.startsWith("$.")) {
            path = path.substring(2);
        }

        String[] parts = path.split("\\.");
        JsonNode current = root;

        for (String part : parts) {
            if (part.contains("[")) {
                // Handle array index
                String fieldName = part.substring(0, part.indexOf("["));
                int index = Integer.parseInt(part.substring(part.indexOf("[") + 1, part.indexOf("]")));

                if (!fieldName.isEmpty()) {
                    current = current.path(fieldName);
                }
                current = current.path(index);
            } else {
                current = current.path(part);
            }
        }

        if (current.isMissingNode()) {
            return null;
        }

        if (current.isTextual()) {
            return current.asText();
        } else if (current.isNumber()) {
            return current.asDouble();
        } else if (current.isBoolean()) {
            return current.asBoolean();
        } else {
            return objectMapper.convertValue(current, Object.class);
        }
    }
}
