package com.des.bottleneck.core.node;

import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.model.RouteEdge;

import java.util.ArrayList;
import java.util.List;

public abstract class Node {
    private final String id;
    private final String name;
    private final List<RouteEdge> outgoingEdges = new ArrayList<>();
    private final List<RouteEdge> incomingEdges = new ArrayList<>();

    public Node(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public abstract void receiveEntity(Entity entity, SimulationEngine engine);

    public boolean canAcceptEntity() {
        return true;
    }

    public void addOutgoingEdge(RouteEdge edge) {
        outgoingEdges.add(edge);
    }

    public void addIncomingEdge(RouteEdge edge) {
        incomingEdges.add(edge);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<RouteEdge> getOutgoingEdges() {
        return outgoingEdges;
    }

    public List<RouteEdge> getIncomingEdges() {
        return incomingEdges;
    }

    public abstract void reset();
}
