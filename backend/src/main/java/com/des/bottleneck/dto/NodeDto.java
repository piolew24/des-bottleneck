package com.des.bottleneck.dto;

import java.util.Map;

public record NodeDto(
        String id,
        String type,
        String name,
        Map<String, Double> position,
        Map<String, Object> parameters
) {}
