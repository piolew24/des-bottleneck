package com.des.bottleneck.core.engine;

import java.util.concurrent.atomic.AtomicLong;

public abstract class Event implements Comparable<Event> {
    private static final AtomicLong SEQUENCE_GENERATOR = new AtomicLong(0);

    private final double timestamp;
    private final int priority;
    private final long sequenceId;

    public Event(double timestamp, int priority) {
        this.timestamp = timestamp;
        this.priority = priority;
        this.sequenceId = SEQUENCE_GENERATOR.incrementAndGet();
    }

    public Event(double timestamp) {
        this(timestamp, 0);
    }

    public abstract void execute(SimulationEngine engine);

    public double getTimestamp() {
        return timestamp;
    }

    public int getPriority() {
        return priority;
    }

    public long getSequenceId() {
        return sequenceId;
    }

    @Override
    public int compareTo(Event other) {
        int timeCompare = Double.compare(this.timestamp, other.timestamp);
        if (timeCompare != 0) {
            return timeCompare;
        }
        int prioCompare = Integer.compare(this.priority, other.priority);
        if (prioCompare != 0) {
            return prioCompare;
        }
        return Long.compare(this.sequenceId, other.sequenceId);
    }
}
