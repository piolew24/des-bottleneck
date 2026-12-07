package com.des.bottleneck.core.node;

import com.des.bottleneck.core.bottleneck.StateTimelineTracker;
import com.des.bottleneck.core.distribution.Distribution;
import com.des.bottleneck.core.engine.ServiceEndEvent;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.model.RouteEdge;
import com.des.bottleneck.core.model.ServerState;

import java.util.Arrays;

public class ServerNode extends Node {
    private final int channelCount;
    private final Distribution serviceTimeDistribution;
    private final StateTimelineTracker stateTracker;

    private final ServerState[] channelStates;
    private final Entity[] channelEntities;
    private final double[] serviceStartTimes;
    private final double[] channelBusyTimes;

    public ServerNode(String id, String name, int channelCount, Distribution serviceTimeDistribution) {
        super(id, name);
        if (channelCount <= 0) {
            throw new IllegalArgumentException("Channel count must be at least 1: " + channelCount);
        }
        this.channelCount = channelCount;
        this.serviceTimeDistribution = serviceTimeDistribution;
        this.stateTracker = new StateTimelineTracker(id);

        this.channelStates = new ServerState[channelCount];
        this.channelEntities = new Entity[channelCount];
        this.serviceStartTimes = new double[channelCount];
        this.channelBusyTimes = new double[channelCount];
        Arrays.fill(channelStates, ServerState.IDLE);
        Arrays.fill(serviceStartTimes, -1.0);
    }

    public ServerNode(String id, String name, Distribution serviceTimeDistribution) {
        this(id, name, 1, serviceTimeDistribution);
    }

    public boolean hasAvailableChannel() {
        for (int i = 0; i < channelCount; i++) {
            if (channelStates[i] == ServerState.IDLE || channelStates[i] == ServerState.STARVED) {
                return true;
            }
        }
        return false;
    }

    public int getAvailableChannelIndex() {
        for (int i = 0; i < channelCount; i++) {
            if (channelStates[i] == ServerState.IDLE || channelStates[i] == ServerState.STARVED) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean canAcceptEntity() {
        return hasAvailableChannel();
    }

    @Override
    public void receiveEntity(Entity entity, SimulationEngine engine) {
        if (!hasAvailableChannel()) {
            throw new IllegalStateException(
                    String.format("Server '%s' has no available channels for entity '%s'", getId(), entity.getId()));
        }
        startService(entity, engine);
    }

    public void startService(Entity entity, SimulationEngine engine) {
        int ch = getAvailableChannelIndex();
        if (ch < 0) {
            throw new IllegalStateException("No available channel in " + getId());
        }

        double now = engine.getCurrentTime();
        channelStates[ch] = ServerState.PROCESSING;
        channelEntities[ch] = entity;
        serviceStartTimes[ch] = now;
        entity.recordVisit(getId());

        updateAggregateStateTracker(now);

        double duration = serviceTimeDistribution.sample();
        entity.addServiceTime(duration);

        engine.recordActivity(
                String.format("Stanowisko '%s': rozpoczęto obróbkę %s (czas: %.2fs)", getName(), entity.getId(), duration),
                getId(),
                null
        );

        engine.scheduleEvent(new ServiceEndEvent(now + duration, this, ch));
    }

    public void onServiceEnd(int channelId, SimulationEngine engine) {
        double now = engine.getCurrentTime();
        Entity entity = channelEntities[channelId];
        if (entity == null) {
            return;
        }

        if (serviceStartTimes[channelId] >= 0.0) {
            channelBusyTimes[channelId] += (now - serviceStartTimes[channelId]);
            serviceStartTimes[channelId] = -1.0;
        }

        RouteEdge edge = selectDownstreamEdge(engine);
        Node downstream = edge != null ? engine.getNode(edge.getTargetNodeId()) : null;
        if (downstream != null && canDownstreamAccept(downstream, engine)) {
            // Can push forward
            channelEntities[channelId] = null;
            channelStates[channelId] = ServerState.IDLE;
            engine.recordActivity(
                    String.format("Stanowisko '%s': ukończono obróbkę %s -> przekazano dalej", getName(), entity.getId()),
                    getId(),
                    edge.getId()
            );
            downstream.receiveEntity(entity, engine);

            pullNextFromUpstream(channelId, engine);
        } else {
            // Downstream cannot accept -> BLOCKING AFTER SERVICE (BAS)
            channelStates[channelId] = ServerState.BLOCKED;
            engine.recordActivity(
                    String.format("Stanowisko '%s': ZABLOKOWANE (BAS) - bufor wyjściowy pełny!", getName()),
                    getId(),
                    null
            );
        }

        updateAggregateStateTracker(now);
    }

    public void tryUnblock(SimulationEngine engine) {
        double now = engine.getCurrentTime();
        boolean stateChanged = false;

        for (int ch = 0; ch < channelCount; ch++) {
            if (channelStates[ch] == ServerState.BLOCKED) {
                Entity entity = channelEntities[ch];
                RouteEdge edge = selectDownstreamEdge(engine);
                Node downstream = edge != null ? engine.getNode(edge.getTargetNodeId()) : null;
                if (downstream != null && canDownstreamAccept(downstream, engine)) {
                    channelEntities[ch] = null;
                    channelStates[ch] = ServerState.IDLE;
                    downstream.receiveEntity(entity, engine);

                    pullNextFromUpstream(ch, engine);
                    stateChanged = true;
                }
            }
        }

        if (stateChanged) {
            updateAggregateStateTracker(now);
        }
    }

    public void initialize(SimulationEngine engine) {
        reset();
        for (int ch = 0; ch < channelCount; ch++) {
            pullNextFromUpstream(ch, engine);
        }
    }

    private void pullNextFromUpstream(int channelId, SimulationEngine engine) {
        double now = engine.getCurrentTime();
        for (RouteEdge edge : getIncomingEdges()) {
            Node upstream = engine.getNode(edge.getSourceNodeId());
            if (upstream instanceof SourceNode sourceNode) {
                Entity nextEntity = sourceNode.produceEntity(engine);
                if (nextEntity != null) {
                    channelStates[channelId] = ServerState.PROCESSING;
                    channelEntities[channelId] = nextEntity;
                    serviceStartTimes[channelId] = now;
                    nextEntity.recordVisit(getId());

                    double duration = serviceTimeDistribution.sample();
                    nextEntity.addServiceTime(duration);
                    engine.scheduleEvent(new ServiceEndEvent(now + duration, this, channelId));
                    updateAggregateStateTracker(now);
                    return;
                }
            } else if (upstream instanceof QueueNode queueNode) {
                channelStates[channelId] = ServerState.PROCESSING;
                Entity nextEntity = queueNode.pollNextEntity(engine);
                if (nextEntity != null) {
                    channelEntities[channelId] = nextEntity;
                    serviceStartTimes[channelId] = now;
                    nextEntity.recordVisit(getId());

                    double duration = serviceTimeDistribution.sample();
                    nextEntity.addServiceTime(duration);
                    engine.scheduleEvent(new ServiceEndEvent(now + duration, this, channelId));
                    updateAggregateStateTracker(now);
                    return;
                } else {
                    channelStates[channelId] = ServerState.IDLE;
                }
            } else if (upstream instanceof ServerNode upstreamServer) {
                for (int ch = 0; ch < upstreamServer.getChannelCount(); ch++) {
                    if (upstreamServer.getChannelState(ch) == ServerState.BLOCKED) {
                        Entity nextEntity = upstreamServer.getAndClearEntity(ch);
                        if (nextEntity != null) {
                            channelStates[channelId] = ServerState.PROCESSING;
                            channelEntities[channelId] = nextEntity;
                            serviceStartTimes[channelId] = now;
                            nextEntity.recordVisit(getId());

                            double duration = serviceTimeDistribution.sample();
                            nextEntity.addServiceTime(duration);
                            engine.scheduleEvent(new ServiceEndEvent(now + duration, this, channelId));

                            upstreamServer.onUnblocked(ch, engine);
                            updateAggregateStateTracker(now);
                            return;
                        }
                    }
                }
            } else if (upstream instanceof RouterNode routerNode) {
                routerNode.notifyUpstream(engine);
                if (channelStates[channelId] == ServerState.PROCESSING) {
                    return;
                }
            }
        }

        // No upstream entity waiting
        channelStates[channelId] = ServerState.STARVED;
        updateAggregateStateTracker(now);
    }

    public ServerState getChannelState(int channelId) {
        return (channelId >= 0 && channelId < channelCount) ? channelStates[channelId] : ServerState.IDLE;
    }

    public Entity getAndClearEntity(int channelId) {
        if (channelId >= 0 && channelId < channelCount) {
            Entity entity = channelEntities[channelId];
            channelEntities[channelId] = null;
            channelStates[channelId] = ServerState.IDLE;
            return entity;
        }
        return null;
    }

    public void onUnblocked(int channelId, SimulationEngine engine) {
        pullNextFromUpstream(channelId, engine);
    }

    private boolean canDownstreamAccept(Node target, SimulationEngine engine) {
        if (target instanceof RouterNode router) {
            return router.canAccept(engine);
        }
        return target.canAcceptEntity();
    }

    private RouteEdge selectDownstreamEdge(SimulationEngine engine) {
        if (getOutgoingEdges().isEmpty()) {
            return null;
        }
        for (RouteEdge edge : getOutgoingEdges()) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target != null && canDownstreamAccept(target, engine)) {
                return edge;
            }
        }
        return getOutgoingEdges().get(0);
    }

    private void updateAggregateStateTracker(double currentTime) {
        // Aggregate state across channels for Roser analysis:
        // If any channel is PROCESSING -> PROCESSING
        // Else if any channel is BLOCKED -> BLOCKED
        // Else if any channel is STARVED -> STARVED
        // Else -> IDLE
        boolean hasProcessing = false;
        boolean hasBlocked = false;
        boolean hasStarved = false;

        for (ServerState s : channelStates) {
            if (s == ServerState.PROCESSING) hasProcessing = true;
            if (s == ServerState.BLOCKED) hasBlocked = true;
            if (s == ServerState.STARVED) hasStarved = true;
        }

        ServerState aggregate = ServerState.IDLE;
        if (hasProcessing) aggregate = ServerState.PROCESSING;
        else if (hasBlocked) aggregate = ServerState.BLOCKED;
        else if (hasStarved) aggregate = ServerState.STARVED;

        stateTracker.recordStateChange(aggregate, currentTime);
    }

    public int getChannelCount() {
        return channelCount;
    }

    public ServerState getAggregateState() {
        return stateTracker.getCurrentState();
    }

    public StateTimelineTracker getStateTracker() {
        return stateTracker;
    }

    public double getTotalBusyTime(double horizon) {
        double total = 0.0;
        for (int ch = 0; ch < channelCount; ch++) {
            total += channelBusyTimes[ch];
            if (channelStates[ch] == ServerState.PROCESSING && serviceStartTimes[ch] >= 0.0 && horizon > serviceStartTimes[ch]) {
                total += (horizon - serviceStartTimes[ch]);
            }
        }
        return total;
    }

    public double getAverageBusyChannels(double horizon) {
        return horizon > 0.0 ? getTotalBusyTime(horizon) / horizon : 0.0;
    }

    public double getUtilization(double horizon) {
        stateTracker.finalizeTimeline(horizon);
        return horizon > 0.0 ? getTotalBusyTime(horizon) / (channelCount * horizon) : 0.0;
    }

    public Distribution getServiceTimeDistribution() {
        return serviceTimeDistribution;
    }

    public Entity getCurrentEntity(int channelId) {
        return (channelId >= 0 && channelId < channelCount) ? channelEntities[channelId] : null;
    }

    @Override
    public void reset() {
        Arrays.fill(channelStates, ServerState.IDLE);
        Arrays.fill(channelEntities, null);
        Arrays.fill(serviceStartTimes, -1.0);
        Arrays.fill(channelBusyTimes, 0.0);
    }
}
