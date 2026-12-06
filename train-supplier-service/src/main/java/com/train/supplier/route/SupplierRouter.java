package com.train.supplier.route;

import com.train.supplier.adapter.SupplierAdapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 供应商路由：按配置（权重/可用状态）选择要调用的供应商适配器。
 * 熔断中的供应商会被剔除。
 */
@Component
public class SupplierRouter {

    private final List<SupplierAdapter> adapters;
    private final SupplierHealthChecker healthChecker;

    public SupplierRouter(List<SupplierAdapter> adapters, SupplierHealthChecker healthChecker) {
        this.adapters = adapters;
        this.healthChecker = healthChecker;
    }

    /**
     * 选出可调用的适配器。
     * @param specifySupplier 指定供应商编码，为空则返回全部健康的
     */
    public List<SupplierAdapter> select(String specifySupplier) {
        return adapters.stream()
                .filter(a -> specifySupplier == null || specifySupplier.isBlank()
                        || a.code().equals(specifySupplier))
                .filter(a -> healthChecker.allow(a.code()))
                .filter(Objects::nonNull)
                .toList();
    }
}
