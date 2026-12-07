package com.des.bottleneck.dto;

import java.util.List;

public record SimulationTraceResultDto(
        List<SimulationStepFrameDto> frames,
        SimulationResultDto finalResult,
        boolean success,
        String message
) {}
