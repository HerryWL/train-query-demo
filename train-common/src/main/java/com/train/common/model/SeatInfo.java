package com.train.common.model;

import com.train.common.enums.SeatStatus;
import com.train.common.enums.SeatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 统一坐席模型（标准化产出）。
 * 数据值与各供应商一致（同源 12306），仅字段名统一。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatInfo implements Serializable {
    private SeatType seatType;
    private Integer remain;
    private BigDecimal price;
    private SeatStatus status;
}
