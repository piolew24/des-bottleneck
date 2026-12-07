package com.des.bottleneck.dto;

public record SimulationRequestDto(
        ProcessModelDto model,
        Double maxTime,
        Integer maxEntities,
        Long seed
) {}
