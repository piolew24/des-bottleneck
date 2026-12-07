package com.des.bottleneck.core.node;

import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.model.QueueDiscipline;
import com.des.bottleneck.core.model.RouteEdge;
import com.des.bottleneck.core.statistics.ObservationAccumulator;
import com.des.bottleneck.core.statistics.TimeWeightedAccumulator;

import java.util.ArrayDeque;
import java.util.Deque;

public class QueueNode extends Node {
    private final int capacity;
    private final QueueDiscipline discipline;
    private final Deque<Entity> buffer = new ArrayDeque<>();

    private final TimeWeightedAccumulator queueLengthTracker = new TimeWeightedAccumulator();
    private final ObservationAccumulator waitTimeTracker = new ObservationAccumulator();

    private int rejectedCount = 0;

    public QueueNode(String id, String name, int capacity, QueueDiscipline discipline) {
        super(id, name);
        this.capacity = capacity <= 0 ? Integer.MAX_VALUE : capacity;
        this.discipline = discipline;
    }

    public QueueNode(String id, String name, int capacity) {
        this(id, name, capacity, QueueDiscipline.FIFO);
    }

    public QueueNode(String id, String name) {
        this(id, name, Integer.MAX_VALUE, QueueDiscipline.FIFO);
    }

    @Override
    public boolean canAcceptEntity() {
        return buffer.size() < capacity;
    }

    @Override
    public void receiveEntity(Entity entity, SimulationEngine engine) {
        double now = engine.getCurrentTime();
        entity.recordVisit(getId());

        // Check if downstream node can accept immediately and queue is empty
        if (buffer.isEmpty()) {
            Node downstream = findAvailableDownstream(engine);
            if (downstream != null) {
                waitTimeTracker.record(0.0);
                downstream.receiveEntity(entity, engine);
                return;
            }
        }

        if (buffer.size() >= capacity) {
            // System is full: balking / rejection (loss system M/M/c/K)
            rejectedCount++;
            return;
        }

        entity.startWaiting(now);
        if (discipline == QueueDiscipline.LIFO) {
            buffer.addFirst(entity);
        } else {
            buffer.addLast(entity);
        }

        queueLengthTracker.update(buffer.size(), now);

        engine.recordActivity(
                String.format("Bufor '%s': przyjęto %s (stan kolejki: %d/%s)",
                        getName(), entity.getId(), buffer.size(), capacity >= 100000 ? "∞" : capacity),
                getId(),
                null
        );
    }

    public Entity pollNextEntity(SimulationEngine engine) {
        if (buffer.isEmpty()) {
            return null;
        }

        double now = engine.getCurrentTime();
        boolean wasFull = (buffer.size() >= capacity);

        Entity entity = buffer.pollFirst();
        if (entity != null) {
            entity.endWaiting(now);
            waitTimeTracker.record(entity.getTotalWaitTime());
        }

        queueLengthTracker.update(buffer.size(), now);

        // If buffer was full and now has space, notify upstream nodes
        if (wasFull) {
            notifyUpstream(engine);
        }

        return entity;
    }

    public void tryDrainQueue(SimulationEngine engine) {
        while (!buffer.isEmpty()) {
            Node downstream = findAvailableDownstream(engine);
            if (downstream != null) {
                Entity entity = pollNextEntity(engine);
                if (entity != null) {
                    downstream.receiveEntity(entity, engine);
                }
            } else {
                break;
            }
        }
    }

    private void notifyUpstream(SimulationEngine engine) {
        for (RouteEdge edge : getIncomingEdges()) {
            Node upstream = engine.getNode(edge.getSourceNodeId());
            if (upstream instanceof ServerNode serverNode) {
                serverNode.tryUnblock(engine);
            } else if (upstream instanceof RouterNode routerNode) {
                routerNode.notifyUpstream(engine);
            } else if (upstream instanceof QueueNode queueNode) {
                queueNode.tryDrainQueue(engine);
            }
        }
    }

    private Node findAvailableDownstream(SimulationEngine engine) {
        for (RouteEdge edge : getOutgoingEdges()) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target instanceof ServerNode server && server.hasAvailableChannel()) {
                return server;
            } else if (target instanceof RouterNode router && router.canAccept(engine)) {
                return router;
            } else if (target instanceof QueueNode queue && queue != this && queue.canAcceptEntity()) {
                return queue;
            } else if (target instanceof SinkNode) {
                return target;
            }
        }
        return null;
    }

    private ServerNode findAvailableDownstreamServer(SimulationEngine engine) {
        for (RouteEdge edge : getOutgoingEdges()) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target instanceof ServerNode server && server.hasAvailableChannel()) {
                return server;
            }
        }
        return null;
    }

    public int getQueueLength() {
        return buffer.size();
    }

    public int getCapacity() {
        return capacity;
    }

    public TimeWeightedAccumulator getQueueLengthTracker() {
        return queueLengthTracker;
    }

    public ObservationAccumulator getWaitTimeTracker() {
        return waitTimeTracker;
    }

    public int getRejectedCount() {
        return rejectedCount;
    }

    @Override
    public void reset() {
        buffer.clear();
        queueLengthTracker.reset();
        waitTimeTracker.reset();
        rejectedCount = 0;
    }
}
