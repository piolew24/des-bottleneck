package com.des.bottleneck.core.model;

public class RouteEdge {
    private final String id;
    private final String sourceNodeId;
    private final String targetNodeId;
    private final double probability;

    public RouteEdge(String id, String sourceNodeId, String targetNodeId, double probability) {
        this.id = id;
        this.sourceNodeId = sourceNodeId;
        this.targetNodeId = targetNodeId;
        this.probability = probability;
    }

    public RouteEdge(String id, String sourceNodeId, String targetNodeId) {
        this(id, sourceNodeId, targetNodeId, 1.0);
    }

    public String getId() {
        return id;
    }

    public String getSourceNodeId() {
        return sourceNodeId;
    }

    public String getTargetNodeId() {
        return targetNodeId;
    }

    public double getProbability() {
        return probability;
    }
}
