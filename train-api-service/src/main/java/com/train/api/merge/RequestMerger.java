package com.train.api.merge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.function.Supplier;

/**
 * 请求合并（singleflight）：同一 key 的并发回源请求合并为一次真实调用。
 * 售票窗口期大量相同线路查询，只需一次供应商调用，其余共享结果。
 */
@Component
public class RequestMerger {

    private static final Logger log = LoggerFactory.getLogger(RequestMerger.class);

    private final ConcurrentHashMap<String, Future<?>> inflight = new ConcurrentHashMap<>();

    /**
     * 合并执行：相同 key 只用 loader 真实加载一次。
     * @return created=true 表示本次创建了真实调用（负责清理），false 表示复用了已有调用
     */
    public <T> MergedResult<T> merge(String key, Supplier<T> loader) {
        Future<?> existing = inflight.get(key);
        if (existing != null) {
            log.debug("请求合并命中, key={}", key);
            return new MergedResult<>((Future<T>) existing, false);
        }

        CompletableFuture<T> future = new CompletableFuture<>();
        Future<?> prev = inflight.putIfAbsent(key, future);
        if (prev != null) {
            return new MergedResult<>((Future<T>) prev, false);
        }

        // 本次负责真实加载
        CompletableFuture.runAsync(() -> {
            try {
                future.complete(loader.get());
            } catch (Exception e) {
                future.completeExceptionally(e);
            } finally {
                inflight.remove(key);
            }
        });

        return new MergedResult<>(future, true);
    }

    public record MergedResult<T>(Future<T> future, boolean created) {
    }
}
