package io.github.yizhao19.console;

import io.github.yizhao19.console.agent.AgentService;
import io.github.yizhao19.console.knowledge.KnowledgeService;
import io.github.yizhao19.console.metrics.MetricsService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleServiceTest {

    @Test
    void agentDeniesWithoutPermission() {
        AgentService service = new AgentService();
        var entry = service.call("guest", List.of("order:read"), "order.refund");
        assertEquals("拒绝", entry.result());
    }

    @Test
    void agentRateLimits() {
        AgentService service = new AgentService();
        String last = "";
        for (int i = 0; i < 8; i++) {
            last = service.call("admin", List.of("order:write"), "order.refund").result();
        }
        assertEquals("限流", last);
    }

    @Test
    void knowledgeAnswerHasCitations() {
        KnowledgeService service = new KnowledgeService();
        var answer = service.ask("Agent 调用工具前怎么控制权限？", 3);
        assertFalse(answer.citations().isEmpty());
        assertTrue(answer.text().contains("[1]"));
    }

    @Test
    void metricsDropsTooLateEvent() {
        MetricsService service = new MetricsService();
        long base = 1_700_000_000_000L;
        service.ingest("/home", base + 130_000);
        service.ingest("/home", base);
        assertEquals(1, service.snapshot().droppedLate());
    }
}
