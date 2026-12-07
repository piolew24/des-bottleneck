package com.des.bottleneck.core.bottleneck;

import com.des.bottleneck.core.model.ServerState;

import java.util.*;

public class StateTimelineTracker {
    private final String nodeId;
    private final List<StateInterval> history = new ArrayList<>();
    private final Map<ServerState, Double> totalTimeInState = new EnumMap<>(ServerState.class);

    private ServerState currentState = ServerState.IDLE;
    private double currentIntervalStartTime = 0.0;

    public StateTimelineTracker(String nodeId) {
        this.nodeId = nodeId;
        for (ServerState s : ServerState.values()) {
            totalTimeInState.put(s, 0.0);
        }
    }

    public synchronized void recordStateChange(ServerState newState, double currentTime) {
        if (newState == currentState) {
            return;
        }

        if (currentTime > currentIntervalStartTime) {
            double duration = currentTime - currentIntervalStartTime;
            StateInterval interval = new StateInterval(currentIntervalStartTime, currentTime, currentState);
            history.add(interval);
            totalTimeInState.merge(currentState, duration, Double::sum);
        }

        this.currentState = newState;
        this.currentIntervalStartTime = currentTime;
    }

    public synchronized void finalizeTimeline(double totalTime) {
        if (totalTime > currentIntervalStartTime) {
            double duration = totalTime - currentIntervalStartTime;
            StateInterval interval = new StateInterval(currentIntervalStartTime, totalTime, currentState);
            history.add(interval);
            totalTimeInState.merge(currentState, duration, Double::sum);
            currentIntervalStartTime = totalTime;
        }
    }

    public synchronized List<StateInterval> getHistory() {
        return new ArrayList<>(history);
    }

    public synchronized Map<ServerState, Double> getTotalTimeInState() {
        return new EnumMap<>(totalTimeInState);
    }

    public synchronized double getTimeInState(ServerState state) {
        return totalTimeInState.getOrDefault(state, 0.0);
    }

    public synchronized double getTimeInState(ServerState state, double startTime, double endTime) {
        if (endTime <= startTime) {
            return 0.0;
        }
        double total = 0.0;
        for (StateInterval interval : history) {
            if (interval.state() == state) {
                double overlap = Math.max(0.0, Math.min(interval.endTime(), endTime) - Math.max(interval.startTime(), startTime));
                total += overlap;
            }
        }
        return total;
    }

    public synchronized ServerState getCurrentState() {
        return currentState;
    }

    public String getNodeId() {
        return nodeId;
    }
}
