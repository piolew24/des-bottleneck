package com.des.bottleneck.core.engine;

import com.des.bottleneck.core.bottleneck.BottleneckAnalysisResult;
import com.des.bottleneck.core.bottleneck.RoserBottleneckAnalyzer;
import com.des.bottleneck.core.bottleneck.StateTimelineTracker;
import com.des.bottleneck.core.model.RouteEdge;
import com.des.bottleneck.core.model.ServerState;
import com.des.bottleneck.core.node.*;

import java.util.*;

public class SimulationEngine {
    private final SimulationClock clock = new SimulationClock();
    private final FutureEventList eventList;
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private long eventsProcessed = 0;
    private boolean initialized = false;

    private String lastEventDescription = "Inicjalizacja symulacji";
    private String lastActiveNodeId = null;
    private String lastActiveEdgeId = null;

    public SimulationEngine() {
        this(new FutureEventList());
    }

    public SimulationEngine(FutureEventList eventList) {
        this.eventList = eventList;
    }

    public FutureEventList getEventList() {
        return eventList;
    }

    public void recordActivity(String description, String nodeId, String edgeId) {
        this.lastEventDescription = description;
        this.lastActiveNodeId = nodeId;
        this.lastActiveEdgeId = edgeId;
    }

    public String getLastEventDescription() {
        return lastEventDescription;
    }

    public String getLastActiveNodeId() {
        return lastActiveNodeId;
    }

    public String getLastActiveEdgeId() {
        return lastActiveEdgeId;
    }

    public void addNode(Node node) {
        nodes.put(node.getId(), node);
    }

    public Node getNode(String id) {
        return nodes.get(id);
    }

    public Map<String, Node> getNodes() {
        return Collections.unmodifiableMap(nodes);
    }

    public void connect(String sourceId, String targetId, double probability) {
        Node source = nodes.get(sourceId);
        Node target = nodes.get(targetId);
        if (source == null || target == null) {
            throw new IllegalArgumentException(
                    String.format("Cannot connect non-existent nodes: %s -> %s", sourceId, targetId));
        }

        String edgeId = "edge-" + sourceId + "-" + targetId;
        RouteEdge edge = new RouteEdge(edgeId, sourceId, targetId, probability);
        source.addOutgoingEdge(edge);
        target.addIncomingEdge(edge);
    }

    public void connect(String sourceId, String targetId) {
        connect(sourceId, targetId, 1.0);
    }

    public void scheduleEvent(Event event) {
        eventList.enqueue(event);
    }

    public void initialize() {
        clock.reset();
        eventList.clear();
        eventsProcessed = 0;

        for (Node node : nodes.values()) {
            node.reset();
            if (node instanceof SourceNode sourceNode) {
                sourceNode.initialize(this);
            }
        }
        for (Node node : nodes.values()) {
            if (node instanceof ServerNode serverNode) {
                serverNode.initialize(this);
            }
        }
        initialized = true;
    }

    public boolean step() {
        if (!initialized) {
            initialize();
        }

        if (eventList.isEmpty()) {
            return false;
        }

        Event event = eventList.dequeue();
        clock.advanceTo(event.getTimestamp());
        event.execute(this);
        eventsProcessed++;
        return true;
    }

    public void runUntil(double maxTime) {
        if (!initialized) {
            initialize();
        }

        while (!eventList.isEmpty()) {
            Event next = eventList.peek();
            if (next.getTimestamp() > maxTime) {
                clock.advanceTo(maxTime);
                break;
            }
            step();
        }
    }

    public void runUntilEntities(int targetCompletedEntities) {
        if (!initialized) {
            initialize();
        }

        while (!eventList.isEmpty()) {
            int completed = getTotalCompletedEntities();
            if (completed >= targetCompletedEntities) {
                break;
            }
            step();
        }
    }

    public BottleneckAnalysisResult analyzeBottlenecks() {
        return analyzeBottlenecks(0.0, clock.getTime());
    }

    public BottleneckAnalysisResult analyzeBottlenecks(double startTime, double endTime) {
        Map<String, StateTimelineTracker> serverTrackers = new LinkedHashMap<>();
        for (Node node : nodes.values()) {
            if (node instanceof ServerNode serverNode) {
                serverTrackers.put(serverNode.getId(), serverNode.getStateTracker());
            }
        }
        return RoserBottleneckAnalyzer.analyze(serverTrackers, startTime, endTime);
    }

    public int getTotalCompletedEntities() {
        int count = 0;
        for (Node node : nodes.values()) {
            if (node instanceof SinkNode sink) {
                count += sink.getProcessedCount();
            }
        }
        return count;
    }

    public double getCurrentTime() {
        return clock.getTime();
    }

    public long getEventsProcessed() {
        return eventsProcessed;
    }

    public int getScheduledEventsCount() {
        return eventList.size();
    }
}
