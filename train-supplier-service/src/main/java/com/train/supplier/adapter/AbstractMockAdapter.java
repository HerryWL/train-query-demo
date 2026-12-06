package com.train.supplier.adapter;

import com.train.common.dto.SupplierRawResponse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mock 适配器基类：内置一份「同源 12306」的车次数据。
 * 三家供应商拿到的车次号、余票、坐席、票价完全一致，
 * 只是各家接口返回的字段名不同——这正是本 demo 要演示的标准化场景。
 */
public abstract class AbstractMockAdapter implements SupplierAdapter {

    /** 模拟一次接口调用的耗时 */
    protected abstract long mockCostMs();

    /** 由子类按自己的字段名组装一条车次记录 */
    protected abstract Map<String, Object> buildRecord(String trainNo, String depTime,
                                                         String arrTime, int secondRemain,
                                                         String price);

    @Override
    public SupplierRawResponse query(String from, String to, String date) {
        long start = System.currentTimeMillis();

        // 模拟同源 12306 的统一数据（三家供应商拿到的数据值完全相同）
        List<Map<String, Object>> records = new ArrayList<>();
        records.add(buildRecord("G12", "08:00", "12:30", 35, "553.0"));
        records.add(buildRecord("G8", "09:00", "13:35", 12, "553.0"));
        records.add(buildRecord("D706", "10:15", "18:40", 88, "305.5"));

        // 模拟接口耗时
        try {
            Thread.sleep(mockCostMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return SupplierRawResponse.builder()
                .supplierCode(code())
                .records(records)
                .costMs(System.currentTimeMillis() - start)
                .build();
    }

    /** 便捷方法：构造有序 Map */
    protected Map<String, Object> record() {
        return new LinkedHashMap<>();
    }
}
