# ai-ops-console

> 智能运营控制台：把 AI Agent 治理、RAG 知识库问答、实时指标与数据大屏整合为一个可交互的完整应用。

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

## 说明

本仓库是零构建的静态演示版，核心机制（混合召回、权限/限流/审计、窗口/水位线）在浏览器内真实运行；
生产形态为 Spring Boot + Vue 前后端分离，Kafka/Flink 实时链路与向量检索服务。

## 本地运行

```bash
python3 -m http.server 8000
# 打开 http://localhost:8000
```

## License

[MIT](LICENSE)
