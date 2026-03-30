package com.ops.troubleshooting.integration;

import java.util.Map;

public interface ApiClient {

    Object executeQuery(Map<String, Object> config, Map<String, Object> context);
}
