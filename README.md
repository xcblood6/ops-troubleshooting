# 运维问题定位系统

一个用于运维人员图形化管理、执行问题定位流程的系统。

## 功能特点

- 图形化流程编辑器
- 流程执行引擎
- 实时执行进度展示
- 多数据源支持 (Prometheus, Elasticsearch)
- 经验知识沉淀

## 抌术栈
- 后端: Spring Boot 3.x + MyBatis Plus + MySQL
- 前端: Vue 3 + TypeScript + Ant Design Vue + LogicFlow

## 项目结构
```
ops-troubleshooting/
├── frontend/           # Vue 3 前端项目
│   └── src/
│       ├── views/         # 页面组件
│       ├── components/    # 可复用组件
│       ├── api/           # API 调用
│       ├── types/         # TypeScript 类型定义
│       └── utils/         # 工具函数
├── backend/            # Spring Boot 后端项目
│   └── src/main/java/com/ops/troubleshooting/
│       ├── controller/   # REST 控制器
│       ├── service/      # 业务服务
│       ├── entity/       # 数据实体
│       ├── repository/   # 数据访问
│       ├── dto/          # 数据传输对象
│       ├── websocket/    # WebSocket 处理
│       ├── config/       # 配置类
│       └── integration/  # 外部系统集成
└── sql/               # 数据库脚本
    └── init.sql
```

## 快速开始
### 后端启动
1. 确保已安装 JDK 17+ 和 Maven
2. 创建 MySQL 数据库并执行 `sql/init.sql`
3. 修改 `application.yml` 中的数据库连接配置
4. 运行:
```bash
cd backend
mvn spring-boot:run
```

### 前端启动
1. 确保已安装 Node.js 18+
2. 运行:
```bash
cd frontend
npm install
npm run dev
```

## API 接口
### 流程模板
- `GET /api/templates` - 获取流程列表
- `GET /api/templates/{id}` - 获取流程详情
- `POST /api/templates` - 创建流程
- `PUT /api/templates/{id}` - 更新流程
- `DELETE /api/templates/{id}` - 删除流程
- `GET /api/templates/search` - 搜索流程

### 流程执行
- `POST /api/executions` - 启动执行
- `GET /api/executions/{id}` - 获取执行详情
- `POST /api/executions/{id}/cancel` - 取消执行
- `GET /api/executions` - 获取执行历史

### 外部系统
- `GET /api/external-systems` - 获取外部系统列表
- `POST /api/external-systems` - 创建外部系统
- `PUT /api/external-systems/{id}` - 更新外部系统
- `DELETE /api/external-systems/{id}` - 删除外部系统
- `POST /api/external-systems/{id}/test` - 测试连通性

## WebSocket
- `ws://host/ws/executions/{executionId}` - 执行进度推送

## 开发计划
- [x] Phase 1: 基础框架搭建
- [x] Phase 2: 流程编辑器
- [x] Phase 3: 执行引擎
- [x] Phase 4: 结果展示
- [x] Phase 5: 优化完善

## License
MIT
