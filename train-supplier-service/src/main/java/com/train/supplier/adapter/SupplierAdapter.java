package com.train.supplier.adapter;

import com.train.common.dto.SupplierRawResponse;

/**
 * 供应商适配器接口。
 * 每家供应商一个实现，屏蔽调用方式与报文字段命名差异。
 * 注意：各供应商票源均来自 12306，数据值一致；差异只在接口字段命名。
 */
public interface SupplierAdapter {

    /** 供应商编码 */
    String code();

    /** 供应商名称 */
    String name();

    /**
     * 查询原始车次数据（未经标准化）。
     * @param from 出发站三字码
     * @param to   到达站三字码
     * @param date 日期
     */
    SupplierRawResponse query(String from, String to, String date);
}
