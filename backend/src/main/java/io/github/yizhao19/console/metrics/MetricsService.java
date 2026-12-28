package io.github.yizhao19.console.metrics;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 实时指标：事件时间滚动窗口 + 水位线 + 迟到事件丢弃计数。 */
@Service
public class MetricsService {

    public record WindowMetric(long windowStart, long windowEnd, long pv) {
    }

    public record Snapshot(long currentWindowPv, long firedWindows, long droppedLate,
                           List<WindowMetric> series) {
    }

    private static final long WINDOW_MS = 60_000;
    private static final long LATENESS_MS = 10_000;

    private final Map<Long, AtomicLong> buckets = new ConcurrentHashMap<>();
    private final List<WindowMetric> fired = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong droppedLate = new AtomicLong();
    private volatile long maxSeen = 0;

    public void ingest(String key, long eventTimeMs) {
        maxSeen = Math.max(maxSeen, eventTimeMs);
        long watermark = maxSeen - LATENESS_MS;
        long start = (eventTimeMs / WINDOW_MS) * WINDOW_MS;
        if (start + WINDOW_MS <= watermark) {
            droppedLate.incrementAndGet();
        } else {
            buckets.computeIfAbsent(start, k -> new AtomicLong()).incrementAndGet();
        }
        drain(watermark);
    }

    private void drain(long watermark) {
        buckets.keySet().stream()
                .filter(start -> start + WINDOW_MS <= watermark)
                .sorted()
                .forEach(start -> {
                    AtomicLong count = buckets.remove(start);
                    if (count != null) {
                        fired.add(new WindowMetric(start, start + WINDOW_MS, count.get()));
                    }
                });
    }

    public Snapshot snapshot() {
        long now = System.currentTimeMillis();
        long currentStart = (now / WINDOW_MS) * WINDOW_MS;
        AtomicLong current = buckets.get(currentStart);
        List<WindowMetric> series;
        synchronized (fired) {
            series = List.copyOf(fired.subList(Math.max(0, fired.size() - 12), fired.size()));
        }
        return new Snapshot(current == null ? 0 : current.get(), fired.size(),
                droppedLate.get(), series);
    }
}
