package com.train.supplier.adapter;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 供应商 A（线上接口对接）—— 蛇形命名风格。
 * 字段：train_code / dep_time / arr_time / left_ticket / price / seat_type
 */
@Component
public class SupplierAAdapter extends AbstractMockAdapter {

    @Override
    public String code() {
        return "SUPPLIER_A";
    }

    @Override
    public String name() {
        return "线上供应商A(蛇形字段)";
    }

    @Override
    protected long mockCostMs() {
        return 40;
    }

    @Override
    protected Map<String, Object> buildRecord(String trainNo, String depTime, String arrTime,
                                              int secondRemain, String price) {
        Map<String, Object> m = record();
        m.put("train_code", trainNo);
        m.put("dep_time", depTime);
        m.put("arr_time", arrTime);
        m.put("left_ticket", secondRemain);
        m.put("price", price);
        m.put("seat_type", "二等座");   // 值来自 12306，一致
        return m;
    }
}
