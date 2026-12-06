package com.train.common.enums;

/** 统一坐席预售状态 */
public enum SeatStatus {
    AVAILABLE("可售"),
    PRESALE("预售"),
    SOLD_OUT("无票");

    private final String desc;

    SeatStatus(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
