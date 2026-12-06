package com.train.supplier.adapter;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 供应商 C（线下自研出票系统数据对接）—— 中文/驼峰命名风格。
 * 字段：trainNo / departTime / arriveTime / remainNum / ticketPrice / seatName
 */
@Component
public class SupplierOfflineAdapter extends AbstractMockAdapter {

    @Override
    public String code() {
        return "SUPPLIER_OFFLINE";
    }

    @Override
    public String name() {
        return "线下自研出票系统";
    }

    @Override
    protected long mockCostMs() {
        return 80;
    }

    @Override
    protected Map<String, Object> buildRecord(String trainNo, String depTime, String arrTime,
                                              int secondRemain, String price) {
        Map<String, Object> m = record();
        m.put("trainNo", trainNo);
        m.put("departTime", depTime);
        m.put("arriveTime", arrTime);
        m.put("remainNum", secondRemain);
        m.put("ticketPrice", price);
        m.put("seatName", "二等座");   // 值来自 12306，一致
        return m;
    }
}
