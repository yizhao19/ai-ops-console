package io.github.yizhao19.console.metrics;

import io.github.yizhao19.console.common.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MetricsController {

    private final MetricsService metrics;

    public MetricsController(MetricsService metrics) {
        this.metrics = metrics;
    }

    public record EventRequest(String key, long timestamp) {
    }

    @PostMapping("/events")
    public ApiResponse<Map<String, Boolean>> ingest(@RequestBody EventRequest request) {
        metrics.ingest(request.key(), request.timestamp());
        return ApiResponse.ok(Map.of("accepted", true));
    }

    @GetMapping("/metrics/realtime")
    public ApiResponse<MetricsService.Snapshot> realtime() {
        return ApiResponse.ok(metrics.snapshot());
    }

    @GetMapping("/dashboard/summary")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.ok(Map.of(
                "cards", List.of(
                        Map.of("label", "今日访问量", "value", "12.85万", "delta", 14.5),
                        Map.of("label", "活跃用户", "value", "8,632", "delta", -5.1),
                        Map.of("label", "转化率", "value", "4.6%", "delta", 12.2),
                        Map.of("label", "Agent 调用量", "value", "3,204", "delta", 28.7)),
                "trend", Map.of(
                        "categories", List.of("周一", "周二", "周三", "周四", "周五", "周六", "周日"),
                        "pv", List.of(8200, 9100, 8800, 9600, 12400, 13100, 12850),
                        "uv", List.of(6100, 6600, 6400, 7000, 8600, 9000, 8632)),
                "rank", List.of(
                        Map.of("name", "首页", "value", 100),
                        Map.of("name", "项目列表", "value", 70),
                        Map.of("name", "文档", "value", 58),
                        Map.of("name", "博客", "value", 42),
                        Map.of("name", "关于", "value", 16))));
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP"));
    }
}
