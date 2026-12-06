package com.train.api.cache;

import com.train.api.component.MqEventPublisher;
import com.train.common.dto.TrainQueryRequest;
import com.train.common.model.TrainInfo;
import com.train.common.rpc.TrainQueryRpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 热门线路主动缓存（预热）。
 * 定时对 TopN 热门线路提前加载车次数据到缓存，避免售票窗口期回源洪峰。
 * 热门线路来源于 MQ 上报的查询热度统计（异步、不阻塞主链路）。
 */
@Component
public class HotLineWarmer {

    private static final Logger log = LoggerFactory.getLogger(HotLineWarmer.class);

    private final MultiLevelCache cache;
    private final TrainQueryRpcService rpcService;
    private final MqEventPublisher mq;

    /** demo 中内置的热门线路配置；生产环境可由热度统计动态计算 */
    private static final List<String[]> HOT_LINES = List.of(
            new String[]{"SHA", "BJP", "2026-11-22"},
            new String[]{"BJP", "SHA", "2026-11-22"}
    );

    public HotLineWarmer(MultiLevelCache cache, TrainQueryRpcService rpcService, MqEventPublisher mq) {
        this.cache = cache;
        this.rpcService = rpcService;
        this.mq = mq;
    }

    /** 每 60 秒预热一次热门线路 */
    @Scheduled(fixedDelay = 60_000, initialDelay = 5_000)
    public void warmHotLines() {
        for (String[] line : HOT_LINES) {
            TrainQueryRequest req = TrainQueryRequest.builder()
                    .from(line[0]).to(line[1]).date(line[2]).build();
            try {
                List<TrainInfo> data = rpcService.queryTrains(req);
                cache.warm(req.cacheKey(), data);
                log.info("热门线路预热完成: {} -> {}, {} 条", line[0], line[1], data.size());
            } catch (Exception e) {
                log.warn("热门线路预热失败: {} -> {}", line[0], line[1], e);
            }
        }
    }
}
