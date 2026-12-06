package com.train.common.rpc;

import com.train.common.dto.TrainQueryRequest;
import com.train.common.model.TrainInfo;

import java.util.List;

/**
 * 供应商标准化 Dubbo 服务接口。
 * 服务二（supplier-service）暴露，服务一（api-service）消费。
 * 入参与出参均为统一模型，服务二内部完成各供应商字段命名映射。
 */
public interface TrainQueryRpcService {

    /**
     * 查询指定线路的统一车次数据。
     *
     * @param request 查询请求
     * @return 标准化后的车次列表（各供应商数据已合并）
     */
    List<TrainInfo> queryTrains(TrainQueryRequest request);

    /**
     * 健康检查：返回供应商平台是否可用。
     */
    boolean health();
}
