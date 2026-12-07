package com.des.bottleneck.core.node;

import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.statistics.ObservationAccumulator;

import java.util.ArrayList;
import java.util.List;

public class SinkNode extends Node {
    private final ObservationAccumulator leadTimeTracker = new ObservationAccumulator();
    private final ObservationAccumulator waitTimeTracker = new ObservationAccumulator();
    private final ObservationAccumulator serviceTimeTracker = new ObservationAccumulator();
    private final List<Entity> sampleEntities = new ArrayList<>();
    private int processedCount = 0;

    public SinkNode(String id, String name) {
        super(id, name);
    }

    @Override
    public void receiveEntity(Entity entity, SimulationEngine engine) {
        double now = engine.getCurrentTime();
        entity.recordVisit(getId());
        processedCount++;

        double leadTime = entity.getLeadTime(now);
        leadTimeTracker.record(leadTime);
        waitTimeTracker.record(entity.getTotalWaitTime());
        serviceTimeTracker.record(entity.getTotalServiceTime());

        engine.recordActivity(
                String.format("Ujście '%s': odebrano wyrób %s (Lead Time: %.2fs)", getName(), entity.getId(), leadTime),
                getId(),
                null
        );

        // Keep a sample for inspection (limit to avoid memory growth in large runs)
        if (sampleEntities.size() < 1000) {
            sampleEntities.add(entity);
        }
    }

    public int getProcessedCount() {
        return processedCount;
    }

    public double getThroughput(double simulationTime) {
        return simulationTime > 0.0 ? (double) processedCount / simulationTime : 0.0;
    }

    public ObservationAccumulator getLeadTimeTracker() {
        return leadTimeTracker;
    }

    public ObservationAccumulator getWaitTimeTracker() {
        return waitTimeTracker;
    }

    public ObservationAccumulator getServiceTimeTracker() {
        return serviceTimeTracker;
    }

    @Override
    public void reset() {
        processedCount = 0;
        leadTimeTracker.reset();
        waitTimeTracker.reset();
        serviceTimeTracker.reset();
        sampleEntities.clear();
    }
}
