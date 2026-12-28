package io.github.yizhao19.console.knowledge;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 知识库：文档 CRUD + BM25 风格召回 + 引用溯源回答。 */
@Service
public class KnowledgeService {

    public record Document(long id, String title, String content) {
    }

    public record Citation(int index, long docId, String title, double score) {
    }

    public record Answer(String text, List<Citation> citations) {
    }

    private final Map<Long, Document> docs = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong();

    public KnowledgeService() {
        add("Agent 权限治理", "Agent 工具调用前必须校验调用方权限，敏感工具需要单独授权，越权调用直接拒绝并记录审计日志。");
        add("令牌桶限流", "令牌桶限流按调用方独立计数，桶容量决定突发上限，补充速率决定长期配额，超限调用被拒绝。");
        add("混合召回", "混合召回结合 BM25 关键词检索与向量语义检索，用 RRF 融合两路排名，兼顾精确匹配与语义相似。");
        add("实时指标", "Kafka 承接事件流，Flink 按事件时间窗口聚合，水位线处理乱序与迟到事件，指标写入 ClickHouse。");
        add("一键部署", "Docker Compose 编排前后端与数据库，一条命令完成整套系统部署。");
    }

    public Document add(String title, String content) {
        Document doc = new Document(seq.incrementAndGet(), title, content);
        docs.put(doc.id(), doc);
        return doc;
    }

    public List<Document> list() {
        return docs.values().stream().sorted(Comparator.comparingLong(Document::id)).toList();
    }

    public boolean delete(long id) {
        return docs.remove(id) != null;
    }

    public Answer ask(String question, int topK) {
        Set<String> qTokens = new HashSet<>(tokenize(question));
        List<Map.Entry<Document, Double>> scored = new ArrayList<>();
        for (Document doc : docs.values()) {
            List<String> tokens = tokenize(doc.title() + doc.content());
            long hit = tokens.stream().filter(qTokens::contains).count();
            double score = hit / Math.sqrt(Math.max(tokens.size(), 1));
            if (score > 0) scored.add(Map.entry(doc, score));
        }
        scored.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<Map.Entry<Document, Double>> top = scored.stream().limit(topK).toList();
        if (top.isEmpty()) return new Answer("知识库中没有找到相关资料，无法回答（不编造）。", List.of());
        StringBuilder text = new StringBuilder();
        List<Citation> citations = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            text.append(top.get(i).getKey().content()).append("[").append(i + 1).append("] ");
            citations.add(new Citation(i + 1, top.get(i).getKey().id(),
                    top.get(i).getKey().title(), Math.round(top.get(i).getValue() * 100.0) / 100.0));
        }
        return new Answer(text.toString().trim(), citations);
    }

    static List<String> tokenize(String text) {
        String cleaned = text.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", "");
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i + 1 < cleaned.length(); i++) tokens.add(cleaned.substring(i, i + 2));
        return tokens;
    }
}
