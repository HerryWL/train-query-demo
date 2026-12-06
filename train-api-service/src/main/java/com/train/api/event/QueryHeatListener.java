package com.train.api.event;

import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 查询热度统计消费者（异步）。
 * 消费 MQ 中的查询事件，累计热度用于动态调整热门线路（demo 中仅打印日志）。
 */
@Component
@RocketMQMessageListener(topic = "train-query-heat", consumerGroup = "train-heat-group")
public class QueryHeatListener implements RocketMQListener<QueryHeatEvent> {

    private static final Logger log = LoggerFactory.getLogger(QueryHeatListener.class);

    @Override
    public void onMessage(QueryHeatEvent event) {
        // 生产环境：写入热度统计存储，定时计算 TopN 热门线路供预热使用
        log.info("热度统计: {} -> {} @ {}", event.getFrom(), event.getTo(), event.getDate());
    }
}
