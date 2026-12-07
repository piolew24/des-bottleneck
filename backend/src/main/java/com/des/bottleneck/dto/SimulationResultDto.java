package com.des.bottleneck.dto;

import com.des.bottleneck.core.bottleneck.BottleneckAnalysisResult;

import java.util.Map;

public record SimulationResultDto(
        double simulationTime,
        int totalCompletedEntities,
        double throughput,
        double averageLeadTime,
        double averageWaitTime,
        long totalEventsProcessed,
        Map<String, Double> averageQueueLengths,
        Map<String, Double> averageWaitTimesByQueue,
        BottleneckAnalysisResult bottleneckAnalysis,
        boolean success,
        String message
) {}
