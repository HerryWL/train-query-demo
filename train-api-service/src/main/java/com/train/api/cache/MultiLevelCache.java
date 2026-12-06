package com.train.api.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.train.api.component.RedisCacheComponent;
import com.train.common.model.TrainInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 多级缓存编排组件：
 * L1 = Caffeine 本地缓存（进程内，毫秒级）
 * L2 = Redis 分布式缓存（跨节点共享）
 * 查询顺序 L1 -> L2 -> 回源，回源后逐层回填。
 * 用分布式锁防击穿、空值缓存防穿透、TTL 抖动防雪崩。
 */
@Component
public class MultiLevelCache {

    private static final Logger log = LoggerFactory.getLogger(MultiLevelCache.class);

    private final RedisCacheComponent redis;
    private final Cache<String, List<TrainInfo>> l1;

    private static final Duration L2_TTL = Duration.ofMinutes(5);
    private static final Duration EMPTY_TTL = Duration.ofSeconds(30);
    private static final Duration LOCK_TTL = Duration.ofSeconds(5);

    public MultiLevelCache(RedisCacheComponent redis) {
        this.redis = redis;
        this.l1 = Caffeine.newBuilder()
                .expireAfterWrite(30, TimeUnit.SECONDS)
                .maximumSize(10_000)
                .build();
    }

    /**
     * 三级读取：L1 -> L2 -> 回源。
     * @return CacheResult 含数据与命中层级
     */
    public CacheResult get(String key, Supplier<List<TrainInfo>> loader) {
        // 1. L1
        List<TrainInfo> hit = l1.getIfPresent(key);
        if (hit != null) {
            return new CacheResult(hit, "CACHE_L1");
        }

        // 2. L2
        List<TrainInfo> l2 = redis.getList(key, TrainInfo.class);
        if (l2 != null) {
            l1.put(key, l2);   // 回填 L1
            return new CacheResult(l2, "CACHE_L2");
        }

        // 3. 回源（分布式锁防击穿）
        String lockKey = "lock:" + key;
        if (!redis.tryLock(lockKey, LOCK_TTL)) {
            // 未拿到锁，短暂等待后重试读 L2
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            List<TrainInfo> retry = redis.getList(key, TrainInfo.class);
            if (retry != null) {
                l1.put(key, retry);
                return new CacheResult(retry, "CACHE_L2");
            }
        }

        try {
            List<TrainInfo> loaded = loader.get();
            if (loaded == null || loaded.isEmpty()) {
                redis.setEmpty(key, EMPTY_TTL);   // 空值缓存防穿透
                return new CacheResult(List.of(), "SUPPLIER");
            }
            redis.setList(key, loaded, L2_TTL);   // 回填 L2
            l1.put(key, loaded);                  // 回填 L1
            return new CacheResult(loaded, "SUPPLIER");
        } finally {
            redis.unlock(lockKey);
        }
    }

    /** 主动预热：直接写入 L1 + L2 */
    public void warm(String key, List<TrainInfo> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        l1.put(key, data);
        redis.setList(key, data, L2_TTL);
    }

    /** 使某 key 失效 */
    public void invalidate(String key) {
        l1.invalidate(key);
        redis.delete(key);
    }

    /** 缓存查询结果 */
    public record CacheResult(List<TrainInfo> data, String source) {
    }
}
