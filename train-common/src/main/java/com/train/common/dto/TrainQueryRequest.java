package com.train.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 车次列表查询请求 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainQueryRequest implements Serializable {
    /** 出发站（三字码，如 SHA） */
    private String from;
    /** 到达站（三字码，如 BJP） */
    private String to;
    /** 日期 yyyy-MM-dd */
    private String date;
    /** 指定供应商编码，为空则路由全部 */
    private String supplier;

    /** 生成缓存 Key：线路 + 日期 */
    public String cacheKey() {
        return "train:list:" + from + ":" + to + ":" + date;
    }
}
