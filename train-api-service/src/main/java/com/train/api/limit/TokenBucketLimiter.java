package com.train.api.limit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 令牌桶限流（简化版，按秒补充令牌）。
 * 超出速率的请求快速失败，保护下游供应商与缓存。
 */
@Component
public class TokenBucketLimiter {

    private static final Logger log = LoggerFactory.getLogger(TokenBucketLimiter.class);

    private final long capacity;
    private final long refillPerSecond;
    private final AtomicLong tokens;
    private volatile long lastRefillNanos;

    public TokenBucketLimiter() {
        this(100, 100);   // 默认每秒 100 个令牌
    }

    public TokenBucketLimiter(long capacity, long refillPerSecond) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.tokens = new AtomicLong(capacity);
        this.lastRefillNanos = System.nanoTime();
    }

    /** 尝试获取一个令牌 */
    public synchronized boolean tryAcquire() {
        refill();
        if (tokens.get() > 0) {
            tokens.decrementAndGet();
            return true;
        }
        log.warn("限流触发, 当前令牌=0");
        return false;
    }

    private void refill() {
        long now = System.nanoTime();
        long elapsedSeconds = (now - lastRefillNanos) / 1_000_000_000L;
        if (elapsedSeconds > 0) {
            long add = elapsedSeconds * refillPerSecond;
            tokens.set(Math.min(capacity, tokens.get() + add));
            lastRefillNanos = now;
        }
    }

    public long availableTokens() {
        refill();
        return tokens.get();
    }
}
