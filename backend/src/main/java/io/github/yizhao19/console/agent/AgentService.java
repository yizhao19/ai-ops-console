package io.github.yizhao19.console.agent;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

/** Agent 工具治理：工具注册表 + 权限校验 + 令牌桶限流 + 审计日志。 */
@Service
public class AgentService {

    public record ToolDef(String name, String description, String requiredPermission) {
    }

    public record AuditEntry(Instant at, String caller, String tool, String result, String detail) {
    }

    private final Map<String, ToolDef> tools = new LinkedHashMap<>();
    private final Deque<AuditEntry> audit = new ConcurrentLinkedDeque<>();
    private final Map<String, AtomicInteger> buckets = new HashMap<>();
    private static final int CAPACITY = 5;

    public AgentService() {
        register(new ToolDef("order.query", "查询订单状态", "order:read"));
        register(new ToolDef("order.refund", "发起订单退款", "order:write"));
        register(new ToolDef("notify.send", "发送站内通知", "notify:send"));
    }

    public void register(ToolDef tool) {
        tools.put(tool.name(), tool);
    }

    public List<ToolDef> tools() {
        return List.copyOf(tools.values());
    }

    public List<AuditEntry> auditLog() {
        return List.copyOf(audit);
    }

    /** 统一受控入口：权限 → 限流 → 执行 → 审计。 */
    public AuditEntry call(String caller, Collection<String> permissions, String toolName) {
        ToolDef tool = tools.get(toolName);
        AuditEntry entry;
        if (tool == null) {
            entry = new AuditEntry(Instant.now(), caller, toolName, "拒绝", "工具不存在");
        } else if (!permissions.contains(tool.requiredPermission())) {
            entry = new AuditEntry(Instant.now(), caller, toolName, "拒绝",
                    "无 " + tool.requiredPermission() + " 权限，执行前拦截");
        } else if (!tryAcquire(caller)) {
            entry = new AuditEntry(Instant.now(), caller, toolName, "限流", "令牌桶已空，超频调用被拒绝");
        } else {
            entry = new AuditEntry(Instant.now(), caller, toolName, "成功", tool.description() + "已执行");
        }
        audit.addFirst(entry);
        return entry;
    }

    private synchronized boolean tryAcquire(String caller) {
        AtomicInteger bucket = buckets.computeIfAbsent(caller, k -> new AtomicInteger(CAPACITY));
        return bucket.getAndUpdate(v -> v > 0 ? v - 1 : 0) > 0;
    }

    /** 令牌补充：由定时任务或测试调用。 */
    public synchronized void refill() {
        buckets.values().forEach(b -> b.updateAndGet(v -> Math.min(CAPACITY, v + 1)));
    }
}
