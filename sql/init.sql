-- =====================================================
-- 运维问题定位系统 数据库初始化脚本
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS ops_troubleshooting DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE ops_troubleshooting;

-- =====================================================
-- 1. 外部系统配置表
-- =====================================================
CREATE TABLE IF NOT EXISTS external_system (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL COMMENT '系统名称',
    type VARCHAR(30) NOT NULL COMMENT '类型：PROMETHEUS/LOG_SYSTEM/CUSTOM',
    base_url VARCHAR(255) NOT NULL COMMENT '基础URL',
    auth_config JSON COMMENT '认证配置',
    description TEXT COMMENT '描述',
    status TINYINT DEFAULT 1 COMMENT '状态：1-启用，0-禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_type (type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='外部系统配置表';

-- =====================================================
-- 2. 流程模板表
-- =====================================================
CREATE TABLE IF NOT EXISTS flow_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '流程名称',
    description TEXT COMMENT '流程描述',
    category VARCHAR(50) COMMENT '分类：如"订单问题"、"数据库问题"',
    problem_symptom TEXT COMMENT '问题现象描述，用于搜索匹配',
    graph_data JSON COMMENT '流程图结构数据(节点、边)',
    status TINYINT DEFAULT 1 COMMENT '状态：1-启用，0-禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category (category),
    INDEX idx_status (status),
    FULLTEXT INDEX ft_name_symptom (name, problem_symptom) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程模板表';

-- =====================================================
-- 3. 流程节点表
-- =====================================================
CREATE TABLE IF NOT EXISTS flow_node (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_id BIGINT NOT NULL COMMENT '所属流程模板ID',
    node_key VARCHAR(50) NOT NULL COMMENT '节点唯一标识(用于关联边)',
    node_type VARCHAR(30) NOT NULL COMMENT '节点类型：START/END/TASK/CONDITION',
    name VARCHAR(100) NOT NULL COMMENT '节点名称',
    description TEXT COMMENT '节点描述',

    -- 任务节点配置
    data_source VARCHAR(30) COMMENT '数据源：PROMETHEUS/LOG_SYSTEM/CUSTOM',
    api_config JSON COMMENT 'API调用配置',
    /*
     * api_config 结构示例:
     * {
     *   "endpoint": "http://prometheus:9090",
     *   "method": "GET",
     *   "path": "/api/v1/query",
     *   "params": {
     *     "query": "rate(http_requests_total[5m])",
     *     "time": "${endTime}"
     *   },
     *   "headers": {},
     *   "resultPath": "$.data.result"
     * }
     */

    -- 判断节点配置
    condition_config JSON COMMENT '条件判断配置',
    /*
     * condition_config 结构示例:
     * {
     *   "expression": "${fullGCCount} > 0",
     *   "trueTarget": "node_check_cache",
     *   "falseTarget": "node_end"
     * }
     */

    -- 经验说明
    experience TEXT COMMENT '定位经验说明，支持Markdown格式',

    -- 位置信息(用于前端展示)
    position_x INT COMMENT 'X坐标',
    position_y INT COMMENT 'Y坐标',

    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_template_id (template_id),
    INDEX idx_node_key (template_id, node_key),
    FOREIGN KEY (template_id) REFERENCES flow_template(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程节点表';

-- =====================================================
-- 4. 流程执行记录表
-- =====================================================
CREATE TABLE IF NOT EXISTS flow_execution (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_id BIGINT NOT NULL COMMENT '执行的流程模板ID',
    template_name VARCHAR(100) COMMENT '快照：流程名称',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/RUNNING/SUCCESS/FAILED/CANCELLED',
    time_range_start DATETIME COMMENT '问题时段开始',
    time_range_end DATETIME COMMENT '问题时段结束',
    input_params JSON COMMENT '输入参数',
    start_time DATETIME COMMENT '执行开始时间',
    end_time DATETIME COMMENT '执行结束时间',
    error_message TEXT COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_template_id (template_id),
    INDEX idx_status (status),
    INDEX idx_start_time (start_time),
    FOREIGN KEY (template_id) REFERENCES flow_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程执行记录表';

-- =====================================================
-- 5. 节点执行记录表
-- =====================================================
CREATE TABLE IF NOT EXISTS node_execution (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    execution_id BIGINT NOT NULL COMMENT '流程执行ID',
    node_id BIGINT COMMENT '节点ID',
    node_key VARCHAR(50) NOT NULL COMMENT '节点标识',
    node_name VARCHAR(100) COMMENT '快照：节点名称',
    node_type VARCHAR(30) COMMENT '快照：节点类型',
    experience TEXT COMMENT '快照：经验说明',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/RUNNING/SUCCESS/FAILED/SKIPPED',
    result_data JSON COMMENT '采集结果数据',
    error_message TEXT COMMENT '错误信息',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_execution_id (execution_id),
    INDEX idx_node_key (execution_id, node_key),
    INDEX idx_status (status),
    FOREIGN KEY (execution_id) REFERENCES flow_execution(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='节点执行记录表';

-- =====================================================
-- 初始化示例数据
-- =====================================================

-- 插入外部系统配置示例
INSERT INTO external_system (name, type, base_url, auth_config, description, status) VALUES
('Prometheus监控', 'PROMETHEUS', 'http://localhost:9090', NULL, 'Prometheus指标监控系统', 1),
('ELK日志系统', 'LOG_SYSTEM', 'http://localhost:9200', '{"type": "basic", "username": "elastic", "password": "changeme"}', 'Elasticsearch日志检索系统', 1);

-- 插入示例流程模板
INSERT INTO flow_template (name, description, category, problem_symptom, graph_data, status) VALUES
('订单积压问题定位', '用于定位订单积压问题的标准流程', '订单问题', '订单处理延迟、订单堆积、处理缓慢',
 JSON_OBJECT(
    'nodes', JSON_ARRAY(
        JSON_OBJECT('id', 'node_start', 'type', 'START', 'x', 100, 'y', 200),
        JSON_OBJECT('id', 'node_check_gc', 'type', 'TASK', 'x', 300, 'y', 200),
        JSON_OBJECT('id', 'node_condition', 'type', 'CONDITION', 'x', 500, 'y', 200),
        JSON_OBJECT('id', 'node_check_cache', 'type', 'TASK', 'x', 700, 'y', 100),
        JSON_OBJECT('id', 'node_check_downstream', 'type', 'TASK', 'x', 700, 'y', 300),
        JSON_OBJECT('id', 'node_end', 'type', 'END', 'x', 900, 'y', 200)
    ),
    'edges', JSON_ARRAY(
        JSON_OBJECT('id', 'e1', 'sourceNodeId', 'node_start', 'targetNodeId', 'node_check_gc'),
        JSON_OBJECT('id', 'e2', 'sourceNodeId', 'node_check_gc', 'targetNodeId', 'node_condition'),
        JSON_OBJECT('id', 'e3', 'sourceNodeId', 'node_condition', 'targetNodeId', 'node_check_cache', 'text', '有FullGC'),
        JSON_OBJECT('id', 'e4', 'sourceNodeId', 'node_condition', 'targetNodeId', 'node_check_downstream', 'text', '无FullGC'),
        JSON_OBJECT('id', 'e5', 'sourceNodeId', 'node_check_cache', 'targetNodeId', 'node_end'),
        JSON_OBJECT('id', 'e6', 'sourceNodeId', 'node_check_downstream', 'targetNodeId', 'node_end')
    )
 ), 1),

('服务响应慢定位', '用于定位服务响应缓慢问题的流程', '性能问题', '接口响应慢、请求超时、延迟高',
 JSON_OBJECT(
    'nodes', JSON_ARRAY(
        JSON_OBJECT('id', 'node_start', 'type', 'START', 'x', 100, 'y', 200),
        JSON_OBJECT('id', 'node_check_cpu', 'type', 'TASK', 'x', 300, 'y', 100),
        JSON_OBJECT('id', 'node_check_memory', 'type', 'TASK', 'x', 300, 'y', 300),
        JSON_OBJECT('id', 'node_check_io', 'type', 'TASK', 'x', 500, 'y', 200),
        JSON_OBJECT('id', 'node_end', 'type', 'END', 'x', 700, 'y', 200)
    ),
    'edges', JSON_ARRAY(
        JSON_OBJECT('id', 'e1', 'sourceNodeId', 'node_start', 'targetNodeId', 'node_check_cpu'),
        JSON_OBJECT('id', 'e2', 'sourceNodeId', 'node_start', 'targetNodeId', 'node_check_memory'),
        JSON_OBJECT('id', 'e3', 'sourceNodeId', 'node_check_cpu', 'targetNodeId', 'node_check_io'),
        JSON_OBJECT('id', 'e4', 'sourceNodeId', 'node_check_memory', 'targetNodeId', 'node_check_io'),
        JSON_OBJECT('id', 'e5', 'sourceNodeId', 'node_check_io', 'targetNodeId', 'node_end')
    )
 ), 1);

-- 插入示例流程节点
INSERT INTO flow_node (template_id, node_key, node_type, name, description, data_source, api_config, condition_config, experience, position_x, position_y) VALUES
-- 订单积压流程节点
(1, 'node_start', 'START', '开始', '流程开始', NULL, NULL, NULL, NULL, 100, 200),
(1, 'node_check_gc', 'TASK', '检查FullGC日志', '检查指定时段内是否存在FullGC日志',
 'LOG_SYSTEM',
 JSON_OBJECT(
    'template', 'search',
    'index', 'logstash-*',
    'conditions', JSON_ARRAY(
        JSON_OBJECT('field', 'level', 'operator', 'eq', 'value', 'ERROR'),
        JSON_OBJECT('field', 'message', 'operator', 'contains', 'value', 'Full GC'),
        JSON_OBJECT('field', 'service', 'operator', 'eq', 'value', '${serviceName}')
    ),
    'size', 100
 ),
 NULL,
 'Full GC频繁通常由以下原因导致：\n1. 内存不足，需检查堆内存配置\n2. 大对象创建频繁，需优化代码\n3. 缓存数据过多，需检查缓存策略\n\n建议先检查JVM堆内存使用情况，如果Old区持续高位，考虑扩容。',
 300, 200),
(1, 'node_condition', 'CONDITION', '是否有FullGC', '根据FullGC检查结果判断下一步',
 NULL, NULL,
 JSON_OBJECT(
    'expression', '${node_check_gc.total} > 0',
    'trueTarget', 'node_check_cache',
    'falseTarget', 'node_check_downstream'
 ),
 '如果存在FullGC，重点检查内存和缓存问题；如果没有FullGC，则检查下游服务响应',
 500, 200),
(1, 'node_check_cache', 'TASK', '检查缓存使用率', '查询Redis缓存使用情况',
 'PROMETHEUS',
 JSON_OBJECT(
    'endpoint', '${prometheus.baseUrl}',
    'method', 'GET',
    'path', '/api/v1/query',
    'params', JSON_OBJECT(
        'query', 'redis_memory_used_bytes / redis_memory_max_bytes * 100',
        'time', '${endTime}'
    ),
    'resultPath', '$.data.result[0].value[1]'
 ),
 NULL,
 '缓存使用率>80%且持续增长时需要关注缓存策略。可能的原因：\n1. 缓存过期时间设置不合理\n2. 缓存穿透导致大量无效数据\n3. 缓存预热数据过多',
 700, 100),
(1, 'node_check_downstream', 'TASK', '检查下游服务响应', '查询下游服务的响应时间',
 'PROMETHEUS',
 JSON_OBJECT(
    'endpoint', '${prometheus.baseUrl}',
    'method', 'GET',
    'path', '/api/v1/query_range',
    'params', JSON_OBJECT(
        'query', 'histogram_quantile(0.95, rate(http_request_duration_seconds_bucket{service="${serviceName}"}[5m]))',
        'start', '${startTime}',
        'end', '${endTime}',
        'step', '60s'
    ),
    'resultPath', '$.data.result'
 ),
 NULL,
 '下游响应时间>500ms且上游请求量大时可能导致订单积压。建议：\n1. 检查下游服务是否有性能问题\n2. 考虑增加超时时间和重试策略\n3. 评估是否需要增加下游服务实例',
 700, 300),
(1, 'node_end', 'END', '结束', '流程结束', NULL, NULL, NULL, NULL, 900, 200),

-- 服务响应慢流程节点
(2, 'node_start', 'START', '开始', '流程开始', NULL, NULL, NULL, NULL, 100, 200),
(2, 'node_check_cpu', 'TASK', '检查CPU使用率', '查询CPU使用率趋势',
 'PROMETHEUS',
 JSON_OBJECT(
    'endpoint', '${prometheus.baseUrl}',
    'method', 'GET',
    'path', '/api/v1/query_range',
    'params', JSON_OBJECT(
        'query', 'rate(process_cpu_seconds_total{service="${serviceName}"}[1m]) * 100',
        'start', '${startTime}',
        'end', '${endTime}',
        'step', '60s'
    ),
    'resultPath', '$.data.result'
 ),
 NULL,
 'CPU使用率持续>80%时需要关注。可能的原因：\n1. 业务逻辑计算密集\n2. 存在死循环或频繁GC\n3. 线程池配置不合理',
 300, 100),
(2, 'node_check_memory', 'TASK', '检查内存使用', '查询JVM内存使用情况',
 'PROMETHEUS',
 JSON_OBJECT(
    'endpoint', '${prometheus.baseUrl}',
    'method', 'GET',
    'path', '/api/v1/query_range',
    'params', JSON_OBJECT(
        'query', 'jvm_memory_used_bytes{area="heap",service="${serviceName}"} / jvm_memory_max_bytes{area="heap",service="${serviceName}"} * 100',
        'start', '${startTime}',
        'end', '${endTime}',
        'step', '60s'
    ),
    'resultPath', '$.data.result'
 ),
 NULL,
 '堆内存使用率>85%时需要关注。建议：\n1. 检查是否存在内存泄漏\n2. 优化大对象创建\n3. 调整JVM参数',
 300, 300),
(2, 'node_check_io', 'TASK', '检查IO等待', '查询磁盘IO等待时间',
 'PROMETHEUS',
 JSON_OBJECT(
    'endpoint', '${prometheus.baseUrl}',
    'method', 'GET',
    'path', '/api/v1/query_range',
    'params', JSON_OBJECT(
        'query', 'rate(node_disk_io_time_seconds_total[5m])',
        'start', '${startTime}',
        'end', '${endTime}',
        'step', '60s'
    ),
    'resultPath', '$.data.result'
 ),
 NULL,
 'IO等待时间过长可能由以下原因导致：\n1. 磁盘性能瓶颈\n2. 日志写入过多\n3. 数据库查询返回大量数据',
 500, 200),
(2, 'node_end', 'END', '结束', '流程结束', NULL, NULL, NULL, NULL, 700, 200);
