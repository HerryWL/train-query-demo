package com.train.api.aggregate;

import com.train.common.model.TrainInfo;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 多源聚合：按车次号+出发时间去重，按出发时间排序 */
@Component
public class TrainAggregator {

    public List<TrainInfo> aggregate(List<TrainInfo> trains) {
        if (trains == null || trains.isEmpty()) {
            return List.of();
        }
        return trains.stream()
                .collect(Collectors.toMap(
                        t -> t.getTrainNo() + "_" + t.getDepTime(),
                        t -> t,
                        (a, b) -> a,
                        java.util.LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparing(TrainInfo::getDepTime))
                .toList();
    }
}
