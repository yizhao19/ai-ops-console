# ai-ops-console

> 智能运营控制台：把 AI Agent 治理、RAG 知识库问答、实时指标与数据大屏整合为一个可交互的完整应用。

![CI](https://github.com/yizhao19/ai-ops-console/actions/workflows/main.yml/badge.svg)

**在线访问**：https://yizhao19.github.io/ai-ops-console/

## 业务场景

企业运营平台需要同时解决四件事：大模型调用业务工具要可控、知识库问答要可信、实时指标要准确、数据大屏要直观。
这个控制台把四个能力做进同一个产品界面，每个模块对应一个开源项目：

| 模块 | 解决的问题 | 对应项目 |
|---|---|---|
| 运营大屏 | 指标口径不一、大屏重复开发 | [data-viz-kit](https://github.com/yizhao19/data-viz-kit) |
| 知识库问答 | 答案编造、来源不可核查 | [rag-playbook](https://github.com/yizhao19/rag-playbook) |
| Agent 工具治理 | 模型越权调用、刷接口、无审计 | [agent-toolkit-java](https://github.com/yizhao19/agent-toolkit-java) |
| 实时指标 | 事件乱序迟到导致指标不准 | [stream-metrics-pipeline](https://github.com/yizhao19/stream-metrics-pipeline) |

系统骨架（鉴权、权限、部署）对应 [spring-vue-starter](https://github.com/yizhao19/spring-vue-starter)。

## 架构

```
浏览器 ──► Nginx ──► 静态前端（大屏 / 问答 / 治理 / 实时指标）
              └──► Spring Boot 后端 ──► JWT+RBAC 鉴权
                                  ├──► 知识库服务（文档 CRUD + 召回 + 引用）
                                  ├──► Agent 治理服务（工具注册 + 权限 + 限流 + 审计）
                                  └──► 实时指标服务（窗口聚合 + 水位线）
```

- **在线版**（GitHub Pages）：静态前端，核心机制在浏览器内运行，无需部署即可体验全部交互
- **完整版**（Docker Compose）：前端 + Spring Boot 后端，登录走真实 JWT，问答/治理/指标走后端 API

## 本地运行（完整版）

```bash
docker compose up --build
# 打开 http://localhost ，演示账号 admin/admin123、guest/guest123
```

后端接口：`POST /api/auth/login`、`POST /api/knowledge/ask`、`POST /api/agent/tools/{name}/call`、
`GET /api/metrics/realtime`、`GET /api/dashboard/summary`，Swagger 文档在 `/swagger-ui.html`。

## License

[MIT](LICENSE)
