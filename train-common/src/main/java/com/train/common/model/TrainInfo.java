package com.train.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 统一车次模型（标准化产出）。
 * 供应商管理平台把各家接口字段命名映射为本模型，数据值保持不变（票源均为 12306）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainInfo implements Serializable {
    /** 车次号 */
    private String trainNo;
    /** 车次类型 G/D/T/K */
    private String trainType;
    private String depStation;
    private String depTime;
    private String arrStation;
    private String arrTime;
    /** 历时（分钟） */
    private Integer duration;
    /** 坐席余票列表 */
    private List<SeatInfo> seats;
    /** 供应商标识（用于溯源与对账） */
    private String source;
}
