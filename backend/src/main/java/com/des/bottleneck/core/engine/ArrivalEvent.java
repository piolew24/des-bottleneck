package com.des.bottleneck.core.engine;

import com.des.bottleneck.core.node.SourceNode;

public class ArrivalEvent extends Event {
    private final SourceNode sourceNode;

    public ArrivalEvent(double timestamp, SourceNode sourceNode) {
        super(timestamp, 1);
        this.sourceNode = sourceNode;
    }

    @Override
    public void execute(SimulationEngine engine) {
        sourceNode.onArrival(engine);
    }

    public SourceNode getSourceNode() {
        return sourceNode;
    }
}
