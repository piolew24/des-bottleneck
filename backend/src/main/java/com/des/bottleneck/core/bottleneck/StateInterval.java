package com.des.bottleneck.core.bottleneck;

import com.des.bottleneck.core.model.ServerState;

public record StateInterval(double startTime, double endTime, ServerState state) {
    public double duration() {
        return Math.max(0.0, endTime - startTime);
    }

    public boolean isActive() {
        return state == ServerState.PROCESSING;
    }
}
