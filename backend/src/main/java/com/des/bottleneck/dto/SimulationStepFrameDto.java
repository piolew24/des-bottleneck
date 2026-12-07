package com.des.bottleneck.dto;

import java.util.Map;

public record SimulationStepFrameDto(
        int stepIndex,
        double currentTime,
        int completedEntities,
        long eventsProcessed,
        Map<String, String> serverStates,
        Map<String, Integer> queueLengths,
        Map<String, Integer> queueCapacities,
        String lastEventDescription,
        String activeEdgeId,
        String activeNodeId
) {}

