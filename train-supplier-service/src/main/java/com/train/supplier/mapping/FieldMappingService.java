package com.train.supplier.mapping;

import com.train.common.dto.SupplierRawResponse;
import com.train.common.enums.SeatStatus;
import com.train.common.enums.SeatType;
import com.train.common.model.SeatInfo;
import com.train.common.model.TrainInfo;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 字段命名映射服务（服务二核心）。
 * 关键认知：各供应商票源均为 12306，车次/坐席/余票数据值一致，
 * 差异只在接口字段命名。因此这里只做「字段名 → 统一字段名」的映射，
 * 不做任何数据内容转换（不归一、不改值）。
 */
@Component
public class FieldMappingService {

    /**
     * 把供应商原始记录映射为统一车次模型。
     * 通过按供应商编码选择对应的字段取值策略，屏蔽字段命名差异。
     */
    public List<TrainInfo> map(SupplierRawResponse raw) {
        if (raw == null || raw.getRecords() == null || raw.getRecords().isEmpty()) {
            return Collections.emptyList();
        }

        List<TrainInfo> result = new ArrayList<>();
        for (Map<String, Object> rec : raw.getRecords()) {
            String supplier = raw.getSupplierCode();

            // 仅字段名映射：不同供应商从不同 key 取同名语义的值
            String trainNo = str(pick(rec, supplier,
                    "SUPPLIER_A", "train_code",
                    "SUPPLIER_B", "checi",
                    "SUPPLIER_OFFLINE", "trainNo"));
            String depTime = str(pick(rec, supplier,
                    "SUPPLIER_A", "dep_time",
                    "SUPPLIER_B", "ftime",
                    "SUPPLIER_OFFLINE", "departTime"));
            String arrTime = str(pick(rec, supplier,
                    "SUPPLIER_A", "arr_time",
                    "SUPPLIER_B", "ttime",
                    "SUPPLIER_OFFLINE", "arriveTime"));
            Object remainObj = pick(rec, supplier,
                    "SUPPLIER_A", "left_ticket",
                    "SUPPLIER_B", "yp",
                    "SUPPLIER_OFFLINE", "remainNum");
            Object priceObj = pick(rec, supplier,
                    "SUPPLIER_A", "price",
                    "SUPPLIER_B", "jg",
                    "SUPPLIER_OFFLINE", "ticketPrice");
            Object seatNameObj = pick(rec, supplier,
                    "SUPPLIER_A", "seat_type",
                    "SUPPLIER_B", "seatType",
                    "SUPPLIER_OFFLINE", "seatName");

            // 组装统一模型：坐席类型按 12306 中文值映射到枚举（值一致，非数据转换）
            SeatInfo seat = SeatInfo.builder()
                    .seatType(SeatType.fromDesc(str(seatNameObj)))
                    .remain(remainObj == null ? 0 : ((Number) remainObj).intValue())
                    .price(priceObj == null ? BigDecimal.ZERO : new BigDecimal(str(priceObj)))
                    .status(remainObj != null && ((Number) remainObj).intValue() > 0
                            ? SeatStatus.AVAILABLE : SeatStatus.SOLD_OUT)
                    .build();

            result.add(TrainInfo.builder()
                    .trainNo(trainNo)
                    .trainType(trainNo == null || trainNo.isEmpty() ? "" : trainNo.substring(0, 1))
                    .depStation("出发站")
                    .depTime(depTime)
                    .arrStation("到达站")
                    .arrTime(arrTime)
                    .seats(Collections.singletonList(seat))
                    .source(supplier)
                    .build());
        }
        return result;
    }

    /** 按供应商编码从记录中取对应字段名的 value（仅字段命名映射） */
    private Object pick(Map<String, Object> rec, String supplier, String... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i].equals(supplier)) {
                return rec.get(pairs[i + 1]);
            }
        }
        return null;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
