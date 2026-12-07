package com.des.bottleneck.core.model;

import java.util.ArrayList;
import java.util.List;

public class Entity {
    private final String id;
    private final String type;
    private final int priority;
    private final double creationTime;

    private double lastWaitStartTime = -1.0;
    private double totalWaitTime = 0.0;
    private double totalServiceTime = 0.0;
    private double totalBlockedTime = 0.0;
    private String currentNodeId;
    private final List<String> history = new ArrayList<>();

    public Entity(String id, String type, int priority, double creationTime) {
        this.id = id;
        this.type = type;
        this.priority = priority;
        this.creationTime = creationTime;
    }

    public Entity(String id, double creationTime) {
        this(id, "DEFAULT", 0, creationTime);
    }

    public void startWaiting(double currentTime) {
        this.lastWaitStartTime = currentTime;
    }

    public void endWaiting(double currentTime) {
        if (lastWaitStartTime >= 0.0) {
            double wait = currentTime - lastWaitStartTime;
            if (wait > 0.0) {
                totalWaitTime += wait;
            }
            lastWaitStartTime = -1.0;
        }
    }

    public void addServiceTime(double duration) {
        if (duration > 0.0) {
            totalServiceTime += duration;
        }
    }

    public void addBlockedTime(double duration) {
        if (duration > 0.0) {
            totalBlockedTime += duration;
        }
    }

    public void recordVisit(String nodeId) {
        this.currentNodeId = nodeId;
        this.history.add(nodeId);
    }

    public double getLeadTime(double exitTime) {
        return Math.max(0.0, exitTime - creationTime);
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public int getPriority() {
        return priority;
    }

    public double getCreationTime() {
        return creationTime;
    }

    public double getTotalWaitTime() {
        return totalWaitTime;
    }

    public double getTotalServiceTime() {
        return totalServiceTime;
    }

    public double getTotalBlockedTime() {
        return totalBlockedTime;
    }

    public String getCurrentNodeId() {
        return currentNodeId;
    }

    public List<String> getHistory() {
        return new ArrayList<>(history);
    }
}
