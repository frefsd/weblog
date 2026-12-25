package com.blog.utils;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 按自然日重置的请求配额限制器（单机 JVM 内存实现）。
 *
 * <p>用于 AI 流式接口的全局/单 IP 每日调用次数兜底，防止刷爆 DeepSeek API 额度。
 * 与 {@link RateLimiter} 的分级限流配合：分钟级限流防突发，日配额防持续消耗。</p>
 *
 * <p>说明：单实例下准确；多实例部署时不共享计数，需改用 Redis 等分布式实现。</p>
 */
@Component
public class DailyQuotaLimiter {

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    /**
     * 尝试获取一次当日配额。
     *
     * @param key      配额维度（如 "global" 或 "ip:1.2.3.4"）
     * @param maxCount 当日允许的最大次数
     * @return true 表示允许，false 表示当日额度已用完
     */
    public boolean tryAcquire(String key, int maxCount) {
        if (maxCount <= 0) {
            return false;
        }
        LocalDate today = LocalDate.now();
        Counter counter = counters.computeIfAbsent(key, ignored -> new Counter(today));
        return counter.tryAcquire(today, maxCount);
    }

    /** 清理已过期的自然日计数，避免长期运行内存增长 */
    public void cleanup() {
        LocalDate today = LocalDate.now();
        counters.entrySet().removeIf(entry -> entry.getValue().isExpired(today));
    }

    private static final class Counter {
        private volatile LocalDate date;
        private final AtomicInteger count;

        private Counter(LocalDate date) {
            this.date = date;
            this.count = new AtomicInteger(0);
        }

        private boolean tryAcquire(LocalDate today, int maxCount) {
            synchronized (this) {
                if (!date.equals(today)) {
                    date = today;
                    count.set(0);
                }
                if (count.get() >= maxCount) {
                    return false;
                }
                count.incrementAndGet();
                return true;
            }
        }

        private boolean isExpired(LocalDate today) {
            return !date.equals(today);
        }
    }
}
