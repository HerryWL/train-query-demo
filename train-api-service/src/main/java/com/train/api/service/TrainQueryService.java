package com.train.api.service;

import com.train.api.aggregate.TrainAggregator;
import com.train.api.cache.MultiLevelCache;
import com.train.api.component.MqEventPublisher;
import com.train.api.event.QueryHeatEvent;
import com.train.api.limit.TokenBucketLimiter;
import com.train.api.merge.RequestMerger;
import com.train.common.dto.TrainQueryRequest;
import com.train.common.dto.TrainQueryResponse;
import com.train.common.model.TrainInfo;
import com.train.common.rpc.TrainQueryRpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * 车次查询业务编排（服务一核心）。
 * 主链路：参数校验 -> 限流 -> 多级缓存(L1/L2) -> 请求合并回源(Dubbo) -> 聚合。
 * 旁路：MQ 异步上报查询热度。
 * 降级：下游异常时读缓存 / 返回空列表，保证查询可用。
 */
@Service
public class TrainQueryService {

    private static final Logger log = LoggerFactory.getLogger(TrainQueryService.class);
    private static final String HEAT_TOPIC = "train-query-heat";

    private final MultiLevelCache cache;
    private final RequestMerger merger;
    private final TokenBucketLimiter limiter;
    private final TrainAggregator aggregator;
    private final TrainQueryRpcService rpcService;
    private final MqEventPublisher mq;

    public TrainQueryService(MultiLevelCache cache, RequestMerger merger,
                             TokenBucketLimiter limiter, TrainAggregator aggregator,
                             TrainQueryRpcService rpcService, MqEventPublisher mq) {
        this.cache = cache;
        this.merger = merger;
        this.limiter = limiter;
        this.aggregator = aggregator;
        this.rpcService = rpcService;
        this.mq = mq;
    }

    public TrainQueryResponse query(TrainQueryRequest req) {
        validate(req);

        // 1. 限流：超阈快速失败并尝试降级读缓存
        if (!limiter.tryAcquire()) {
            return degraded(req, "RATE_LIMITED");
        }

        String key = req.cacheKey();

        // 2. 多级缓存 + 请求合并回源
        MultiLevelCache.CacheResult result = cache.get(key, () -> loadWithMerger(key, req));
        List<TrainInfo> trains = aggregator.aggregate(result.data());

        // 3. 旁路：异步上报查询热度（不阻塞主链路）
        mq.publishAsync(HEAT_TOPIC, QueryHeatEvent.builder()
                .from(req.getFrom()).to(req.getTo()).date(req.getDate())
                .timestamp(System.currentTimeMillis()).build());

        return TrainQueryResponse.ok(trains, result.source());
    }

    /** 请求合并回源：同一 key 并发只调用一次 Dubbo 服务 */
    private List<TrainInfo> loadWithMerger(String key, TrainQueryRequest req) {
        RequestMerger.MergedResult<List<TrainInfo>> merged =
                merger.merge(key, () -> rpcService.queryTrains(req));
        try {
            return merged.future().get(3, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("回源失败，触发降级, key={}", key, e);
            throw new RuntimeException("下游服务不可用", e);
        }
    }

    /** 降级限流：尝试读 L1/L2，没有则返回空列表（业务上提示稍后重试） */
    private TrainQueryResponse degraded(TrainQueryRequest req, String reason) {
        try {
            MultiLevelCache.CacheResult cached = cache.get(req.cacheKey(), () -> List.of());
            if (cached.data() != null && !cached.data().isEmpty()) {
                return TrainQueryResponse.ok(cached.data(), "DEGRADED");
            }
        } catch (Exception ignored) {
            // 缓存也失败，继续走空结果
        }
        log.warn("降级返回空结果, reason={}", reason);
        return TrainQueryResponse.ok(List.of(), "DEGRADED");
    }

    private void validate(TrainQueryRequest req) {
        if (req == null || isBlank(req.getFrom()) || isBlank(req.getTo()) || isBlank(req.getDate())) {
            throw new IllegalArgumentException("from/to/date 不能为空");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
