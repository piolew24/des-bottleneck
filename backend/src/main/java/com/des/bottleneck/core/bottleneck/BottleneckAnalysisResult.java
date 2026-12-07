package com.des.bottleneck.core.bottleneck;

import java.util.Map;

public record BottleneckAnalysisResult(
        String primaryBottleneckNodeId,
        double primaryBottleneckPercentage,
        Map<String, Double> roserBottleneckPercentages,
        Map<String, Double> utilizationPercentages,
        Map<String, Double> blockedPercentages,
        Map<String, Double> starvedPercentages,
        String analysisSummary
) {}
