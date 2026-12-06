package com.train.supplier.rpc;

import com.train.common.dto.SupplierRawResponse;
import com.train.common.dto.TrainQueryRequest;
import com.train.common.model.TrainInfo;
import com.train.common.rpc.TrainQueryRpcService;
import com.train.supplier.adapter.SupplierAdapter;
import com.train.supplier.mapping.FieldMappingService;
import com.train.supplier.route.SupplierHealthChecker;
import com.train.supplier.route.SupplierRouter;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 服务二：供应商标准化 Dubbo 服务实现 */
@DubboService(version = "1.0.0")
public class TrainQueryRpcServiceImpl implements TrainQueryRpcService {

    private static final Logger log = LoggerFactory.getLogger(TrainQueryRpcServiceImpl.class);

    private final SupplierRouter router;
    private final FieldMappingService mappingService;
    private final SupplierHealthChecker healthChecker;

    public TrainQueryRpcServiceImpl(SupplierRouter router, FieldMappingService mappingService,
                                    SupplierHealthChecker healthChecker) {
        this.router = router;
        this.mappingService = mappingService;
        this.healthChecker = healthChecker;
    }

    @Override
    public List<TrainInfo> queryTrains(TrainQueryRequest request) {
        List<SupplierAdapter> adapters = router.select(request.getSupplier());
        List<TrainInfo> all = new ArrayList<>();

        for (SupplierAdapter adapter : adapters) {
            try {
                SupplierRawResponse raw = adapter.query(
                        request.getFrom(), request.getTo(), request.getDate());
                List<TrainInfo> mapped = mappingService.map(raw);
                all.addAll(mapped);
                healthChecker.recordSuccess(adapter.code());
                log.info("供应商 {} 返回 {} 条车次, 耗时 {}ms",
                        adapter.code(), mapped.size(), raw.getCostMs());
            } catch (Exception e) {
                healthChecker.recordFailure(adapter.code());
                log.error("供应商 {} 查询失败, code={}", adapter.code(), adapter.name(), e);
            }
        }

        // 数据同源 12306，多供应商结果按车次号+出发时间去重后排序
        return all.stream()
                .collect(java.util.stream.Collectors.toMap(
                        t -> t.getTrainNo() + "_" + t.getDepTime(),
                        t -> t, (a, b) -> a))
                .values().stream()
                .sorted(Comparator.comparing(TrainInfo::getDepTime))
                .toList();
    }

    @Override
    public boolean health() {
        return true;
    }
}
