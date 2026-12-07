package com.des.bottleneck.core.engine;

import java.util.PriorityQueue;

public class FutureEventList {
    private final PriorityQueue<Event> queue = new PriorityQueue<>();

    public void enqueue(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("Cannot enqueue null event");
        }
        queue.add(event);
    }

    public Event dequeue() {
        return queue.poll();
    }

    public Event peek() {
        return queue.peek();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int size() {
        return queue.size();
    }

    public void clear() {
        queue.clear();
    }
}
