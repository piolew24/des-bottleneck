package com.des.bottleneck.dto;

public record EdgeDto(
        String id,
        String source,
        String target,
        Double probability
) {}
