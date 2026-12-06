package com.train.api.controller;

import com.train.api.service.TrainQueryService;
import com.train.common.dto.TrainQueryRequest;
import com.train.common.dto.TrainQueryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 对外 REST 接口 */
@RestController
@RequestMapping("/api/train")
public class TrainQueryController {

    private final TrainQueryService queryService;

    public TrainQueryController(TrainQueryService queryService) {
        this.queryService = queryService;
    }

    /** 车次列表查询：GET /api/train/list?from=SHA&to=BJP&date=2026-11-22 */
    @GetMapping("/list")
    public TrainQueryResponse list(@RequestParam String from,
                                   @RequestParam String to,
                                   @RequestParam String date,
                                   @RequestParam(required = false) String supplier) {
        return queryService.query(TrainQueryRequest.builder()
                .from(from).to(to).date(date).supplier(supplier).build());
    }

    /** 健康检查 */
    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "train-api-service");
    }
}
