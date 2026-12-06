package com.train.supplier.adapter;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 供应商 B（线上接口对接）—— 缩写/驼峰命名风格。
 * 字段：checi / ftime / ttime / yp / jg / seatType
 */
@Component
public class SupplierBAdapter extends AbstractMockAdapter {

    @Override
    public String code() {
        return "SUPPLIER_B";
    }

    @Override
    public String name() {
        return "线上供应商B(缩写字段)";
    }

    @Override
    protected long mockCostMs() {
        return 60;
    }

    @Override
    protected Map<String, Object> buildRecord(String trainNo, String depTime, String arrTime,
                                              int secondRemain, String price) {
        Map<String, Object> m = record();
        m.put("checi", trainNo);
        m.put("ftime", depTime);
        m.put("ttime", arrTime);
        m.put("yp", secondRemain);
        m.put("jg", price);
        m.put("seatType", "二等座");   // 值来自 12306，一致
        return m;
    }
}
