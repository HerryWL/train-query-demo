package com.train.api.component;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * MQ 事件发布组件封装。
 * 业务代码只依赖本组件，不直接接触 RocketMQTemplate。
 * 用于查询热度统计等异步场景，不阻塞查询主链路。
 */
@Component
public class MqEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MqEventPublisher.class);

    private final RocketMQTemplate rocketMQTemplate;

    public MqEventPublisher(RocketMQTemplate rocketMQTemplate) {
        this.rocketMQTemplate = rocketMQTemplate;
    }

    /** 异步发送事件（fire-and-forget） */
    public void publishAsync(String topic, Object event) {
        try {
            rocketMQTemplate.asyncSend(topic, event, new org.apache.rocketmq.client.producer.SendCallback() {
                @Override
                public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                    log.debug("MQ 事件发送成功, topic={}, msgId={}", topic, sendResult.getMsgId());
                }

                @Override
                public void onException(Throwable e) {
                    log.warn("MQ 事件发送失败, topic={}", topic, e);
                }
            });
        } catch (Exception e) {
            // MQ 是异步辅助链路，失败不影响主流程
            log.warn("MQ 发布异常（已忽略）, topic={}", topic, e);
        }
    }
}
