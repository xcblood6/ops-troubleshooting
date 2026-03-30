package com.ops.troubleshooting.integration;

import com.ops.troubleshooting.entity.ExternalSystem;
import com.ops.troubleshooting.repository.ExternalSystemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class ApiClientFactory {

    private final PrometheusClient prometheusClient;
    private final ElasticsearchClient elasticsearchClient;
    private final ExternalSystemRepository externalSystemRepository;

    private final Map<String, String> systemTypeCache = new ConcurrentHashMap<>();

    public ApiClient getClient(String dataSource) {
        if (dataSource == null) {
            throw new IllegalArgumentException("Data source cannot be null");
        }

        switch (dataSource.toUpperCase()) {
            case "PROMETHEUS":
                return prometheusClient;
            case "LOG_SYSTEM":
            case "ELASTICSEARCH":
                return elasticsearchClient;
            case "CUSTOM":
                // For custom, default to prometheus-like REST API
                return prometheusClient;
            default:
                throw new IllegalArgumentException("Unknown data source: " + dataSource);
        }
    }

    public String getSystemBaseUrl(String systemName) {
        String cachedUrl = systemTypeCache.get(systemName);
        if (cachedUrl != null) {
            return cachedUrl;
        }

        List<ExternalSystem> systems = externalSystemRepository.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExternalSystem>()
                        .eq(ExternalSystem::getName, systemName)
                        .eq(ExternalSystem::getStatus, 1)
        );

        if (!systems.isEmpty()) {
            String baseUrl = systems.get(0).getBaseUrl();
            systemTypeCache.put(systemName, baseUrl);
            return baseUrl;
        }

        return null;
    }

    public void refreshCache() {
        systemTypeCache.clear();
    }
}
