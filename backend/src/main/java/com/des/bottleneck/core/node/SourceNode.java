package com.des.bottleneck.core.node;

import com.des.bottleneck.core.distribution.Distribution;
import com.des.bottleneck.core.engine.ArrivalEvent;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.model.RouteEdge;

public class SourceNode extends Node {
    private final Distribution interArrivalDistribution;
    private final int maxEntities;
    private final boolean onDemand;
    private int generatedCount = 0;

    public SourceNode(String id, String name, Distribution interArrivalDistribution, int maxEntities) {
        super(id, name);
        this.interArrivalDistribution = interArrivalDistribution;
        this.maxEntities = maxEntities;
        this.onDemand = false;
    }

    public SourceNode(String id, String name, Distribution interArrivalDistribution) {
        this(id, name, interArrivalDistribution, -1);
    }

    public SourceNode(String id, String name) {
        super(id, name);
        this.interArrivalDistribution = null;
        this.maxEntities = -1;
        this.onDemand = true;
    }

    public void initialize(SimulationEngine engine) {
        generatedCount = 0;
        if (!onDemand && interArrivalDistribution != null) {
            scheduleNextArrival(engine, engine.getCurrentTime());
        }
    }

    public Entity produceEntity(SimulationEngine engine) {
        if (maxEntities > 0 && generatedCount >= maxEntities) {
            return null;
        }
        generatedCount++;
        Entity entity = new Entity(getId() + "-e" + generatedCount, engine.getCurrentTime());
        entity.recordVisit(getId());
        return entity;
    }

    public void scheduleNextArrival(SimulationEngine engine, double baseTime) {
        if (maxEntities > 0 && generatedCount >= maxEntities) {
            return;
        }
        double delta = interArrivalDistribution.sample();
        double arrivalTime = baseTime + delta;
        engine.scheduleEvent(new ArrivalEvent(arrivalTime, this));
    }

    public void onArrival(SimulationEngine engine) {
        if (maxEntities > 0 && generatedCount >= maxEntities) {
            return;
        }

        generatedCount++;
        Entity entity = new Entity(getId() + "-e" + generatedCount, engine.getCurrentTime());
        entity.recordVisit(getId());

        // Push to downstream node
        pushDownstream(entity, engine);

        // Schedule next arrival
        if (maxEntities <= 0 || generatedCount < maxEntities) {
            scheduleNextArrival(engine, engine.getCurrentTime());
        }
    }

    private void pushDownstream(Entity entity, SimulationEngine engine) {
        for (RouteEdge edge : getOutgoingEdges()) {
            Node targetNode = engine.getNode(edge.getTargetNodeId());
            if (targetNode == null) {
                continue;
            }
            boolean canAccept = (targetNode instanceof RouterNode router)
                    ? router.canAccept(engine)
                    : targetNode.canAcceptEntity();
            if (canAccept) {
                engine.recordActivity(
                        String.format("Źródło '%s': wygenerowano zlecenie %s -> przekazanie", getName(), entity.getId()),
                        getId(),
                        edge.getId()
                );
                targetNode.receiveEntity(entity, engine);
                return;
            }
        }
    }

    @Override
    public void receiveEntity(Entity entity, SimulationEngine engine) {
        // Source nodes do not receive external entities
        throw novelUnsupportedOperationException();
    }

    private UnsupportedOperationException novelUnsupportedOperationException() {
        return new UnsupportedOperationException("SourceNode cannot receive entities from other nodes");
    }

    public int getGeneratedCount() {
        return generatedCount;
    }

    public Distribution getInterArrivalDistribution() {
        return interArrivalDistribution;
    }

    public int getMaxEntities() {
        return maxEntities;
    }

    @Override
    public void reset() {
        generatedCount = 0;
    }
}
