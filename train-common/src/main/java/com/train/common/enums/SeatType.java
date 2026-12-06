package com.train.common.enums;

/**
 * 统一坐席类型（标准化产出）。
 * 各供应商字段名不同（seat_type / seatType / seatName），但字段值均来自 12306，内容一致。
 */
public enum SeatType {
    SECOND("二等座"),
    FIRST("一等座"),
    BUSINESS("商务座"),
    HARD_SEAT("硬座"),
    HARD_SLEEPER("硬卧"),
    SOFT_SLEEPER("软卧"),
    NO_SEAT("无座");

    private final String desc;

    SeatType(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    /** 按中文名反查，供线下出票系统等返回中文字段名的适配使用 */
    public static SeatType fromDesc(String desc) {
        if (desc == null) {
            return NO_SEAT;
        }
        for (SeatType t : values()) {
            if (t.desc.equals(desc)) {
                return t;
            }
        }
        return NO_SEAT;
    }
}
