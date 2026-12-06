package com.train.api.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存组件封装（L2）。
 * 业务代码只依赖本组件，不直接接触 RedisTemplate，便于统一治理与切换。
 * 提供：读写、过期、主动预热写入、分布式锁（防击穿）。
 */
@Component
public class RedisCacheComponent {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheComponent.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheComponent(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    /** 读缓存并反序列化为 List */
    public <T> List<T> getList(String key, Class<T> clazz) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null || json.isEmpty()) {
                return null;
            }
            return objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, clazz));
        } catch (JsonProcessingException e) {
            log.warn("缓存反序列化失败, key={}", key, e);
            return null;
        }
    }

    /** 写缓存（带 TTL） */
    public <T> void setList(String key, List<T> value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            // TTL 加随机抖动，防雪崩
            long jitter = (long) (Math.random() * 10);
            stringRedisTemplate.opsForValue().set(key, json, ttl.plusSeconds(jitter));
        } catch (JsonProcessingException e) {
            log.warn("缓存序列化失败, key={}", key, e);
        }
    }

    /** 删除缓存 */
    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }

    /** 缓存空值（防穿透），短 TTL */
    public void setEmpty(String key, Duration ttl) {
        stringRedisTemplate.opsForValue().set(key, "[]", ttl);
    }

    /** 尝试获取分布式锁（防击穿：只放一个请求回源） */
    public boolean tryLock(String lockKey, Duration expire) {
        Boolean ok = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", expire);
        return Boolean.TRUE.equals(ok);
    }

    public void unlock(String lockKey) {
        stringRedisTemplate.delete(lockKey);
    }
}
