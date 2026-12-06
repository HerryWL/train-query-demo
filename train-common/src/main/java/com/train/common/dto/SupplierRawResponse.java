package com.train.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 供应商原始响应载体。
 * 用 Map 承载各家字段命名各异的报文（如 train_code / checi / trainNo），
 * 由供应商管理平台统一映射为 TrainInfo。数据值来自 12306。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRawResponse implements Serializable {
    /** 供应商编码 */
    private String supplierCode;
    /** 原始车次记录列表，每条记录是一组字段名->值 */
    private List<Map<String, Object>> records;
    /** 响应耗时（ms），用于健康探测 */
    private long costMs;
}
