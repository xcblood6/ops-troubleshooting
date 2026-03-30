package com.ops.troubleshooting.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class ElasticsearchClient implements ApiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Object executeQuery(Map<String, Object> config, Map<String, Object> context) {
        String baseUrl = resolveVariables((String) config.get("endpoint"), context);
        String index = resolveVariables((String) config.get("index"), context);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) config.get("conditions");
        int size = (int) config.getOrDefault("size", 100);

        try {
            String url = baseUrl + "/" + index + "/_search";

            Map<String, Object> query = buildQuery(conditions, context, size);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(query, headers);

            log.info("Executing Elasticsearch query: {}", url);
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                return extractResults(root, config);
            }

            return null;
        } catch (Exception e) {
            log.error("Failed to execute Elasticsearch query", e);
            throw new RuntimeException("Elasticsearch query failed: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildQuery(List<Map<String, Object>> conditions, Map<String, Object> context, int size) {
        List<Map<String, Object>> mustClauses = new ArrayList<>();

        // Add time range filter
        Map<String, Object> timeRange = new HashMap<>();
        Map<String, Object> timeRangeValue = new HashMap<>();

        LocalDateTime startTime = (LocalDateTime) context.get("startTime");
        LocalDateTime endTime = (LocalDateTime) context.get("endTime");

        if (startTime != null && endTime != null) {
            timeRangeValue.put("gte", startTime.format(DateTimeFormatter.ISO_DATE_TIME));
            timeRangeValue.put("lte", endTime.format(DateTimeFormatter.ISO_DATE_TIME));
            timeRange.put("@timestamp", timeRangeValue);

            mustClauses.add(buildRangeClause(timeRange));
        }

        // Add user conditions
        if (conditions != null) {
            for (Map<String, Object> condition : conditions) {
                String field = resolveVariables((String) condition.get("field"), context);
                String operator = (String) condition.get("operator");
                String value = resolveVariables(String.valueOf(condition.get("value")), context);

                Map<String, Object> clause = buildConditionClause(field, operator, value);
                if (clause != null) {
                    mustClauses.add(clause);
                }
            }
        }

        Map<String, Object> query = new HashMap<>();
        Map<String, Object> boolClause = new HashMap<>();
        boolClause.put("must", mustClauses);
        query.put("query", Collections.singletonMap("bool", boolClause));
        query.put("size", size);

        // Build timestamp sort
        Map<String, Object> timestampSort = new HashMap<>();
        timestampSort.put("order", "desc");
        query.put("sort", Collections.singletonList(Collections.singletonMap("@timestamp", timestampSort)));

        return query;
    }

    private Map<String, Object> buildRangeClause(Map<String, Object> timeRange) {
        Map<String, Object> rangeMap = new HashMap<>();
        rangeMap.put("range", timeRange);
        return rangeMap;
    }

    private Map<String, Object> buildConditionClause(String field, String operator, String value) {
        Map<String, Object> clause = new HashMap<>();

        switch (operator) {
            case "eq":
            case "equals":
                Map<String, Object> termClause = new HashMap<>();
                termClause.put(field, value);
                clause.put("term", termClause);
                break;
            case "contains":
                Map<String, Object> wildcardClause = new HashMap<>();
                wildcardClause.put(field, "*" + value + "*");
                clause.put("wildcard", wildcardClause);
                break;
            case "gt":
            case "gte":
            case "lt":
            case "lte":
                Map<String, Object> rangeClause = new HashMap<>();
                Map<String, Object> rangeValue = new HashMap<>();
                rangeValue.put(operator, value);
                rangeClause.put(field, rangeValue);
                clause.put("range", rangeClause);
                break;
            default:
                return null;
        }

        return clause;
    }

    private Object extractResults(JsonNode root, Map<String, Object> config) {
        String resultPath = (String) config.get("resultPath");

        JsonNode hits = root.path("hits").path("hits");
        List<Map<String, Object>> results = new ArrayList<>();

        for (JsonNode hit : hits) {
            JsonNode source = hit.path("_source");
            Map<String, Object> doc = objectMapper.convertValue(source, Map.class);
            if (doc != null) {
                results.add(doc);
            }
        }

        if (resultPath != null && resultPath.equals("first")) {
            return results.isEmpty() ? null : results.get(0);
        }

        return results;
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

        // Handle Elasticsearch base URL
        if (context.containsKey("elasticsearch.baseUrl")) {
            result = result.replace("${elasticsearch.baseUrl}", String.valueOf(context.get("elasticsearch.baseUrl")));
        }

        return result;
    }
}
