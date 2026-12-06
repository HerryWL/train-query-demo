package com.train.common.dto;

import com.train.common.model.TrainInfo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/** 对外统一响应 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainQueryResponse implements Serializable {
    private int code;
    private String message;
    private List<TrainInfo> trains;
    /** 数据来源：CACHE_L1 / CACHE_L2 / SUPPLIER / DEGRADED */
    private String source;

    public static TrainQueryResponse ok(List<TrainInfo> trains, String source) {
        return TrainQueryResponse.builder()
                .code(0).message("success").trains(trains).source(source).build();
    }

    public static TrainQueryResponse fail(int code, String message) {
        return TrainQueryResponse.builder().code(code).message(message).build();
    }
}
