package com.des.bottleneck.dto;

import java.util.List;
import java.util.Map;

public record ProcessModelDto(
        String id,
        String name,
        List<NodeDto> nodes,
        List<EdgeDto> edges
) {}
