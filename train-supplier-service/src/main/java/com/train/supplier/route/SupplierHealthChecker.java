package com.train.supplier.route;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 供应商健康探测与熔断（简化实现）。
 * 连续失败达到阈值后熔断该供应商，冷却期后半开恢复。
 */
@Component
public class SupplierHealthChecker {

    private static final int FAIL_THRESHOLD = 3;
    private static final long COOL_DOWN_MS = 30_000L;

    /** 供应商 -> 连续失败次数 */
    private final Map<String, AtomicInteger> failCounter = new ConcurrentHashMap<>();
    /** 供应商 -> 熔断开始时间 */
    private final Map<String, Long> circuitOpenTime = new ConcurrentHashMap<>();

    /** 是否允许调用该供应商 */
    public boolean allow(String supplier) {
        Long openAt = circuitOpenTime.get(supplier);
        if (openAt == null) {
            return true;
        }
        // 冷却期结束 -> 半开，尝试恢复
        if (System.currentTimeMillis() - openAt > COOL_DOWN_MS) {
            circuitOpenTime.remove(supplier);
            failCounter.put(supplier, new AtomicInteger(0));
            return true;
        }
        return false;
    }

    public void recordSuccess(String supplier) {
        failCounter.put(supplier, new AtomicInteger(0));
        circuitOpenTime.remove(supplier);
    }

    public void recordFailure(String supplier) {
        int fails = failCounter.computeIfAbsent(supplier, k -> new AtomicInteger(0))
                .incrementAndGet();
        if (fails >= FAIL_THRESHOLD) {
            circuitOpenTime.put(supplier, System.currentTimeMillis());
        }
    }

    public boolean isCircuitOpen(String supplier) {
        return circuitOpenTime.containsKey(supplier);
    }
}
