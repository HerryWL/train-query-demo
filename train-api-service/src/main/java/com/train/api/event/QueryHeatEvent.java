package com.train.api.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 查询热度事件（MQ 异步上报） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryHeatEvent implements Serializable {
    private String from;
    private String to;
    private String date;
    private long timestamp;
}
