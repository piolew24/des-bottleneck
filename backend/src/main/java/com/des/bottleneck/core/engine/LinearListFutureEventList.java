package com.des.bottleneck.core.engine;

import java.util.LinkedList;
import java.util.ListIterator;

/**
 * Referencyjna implementacja kolejki przyszłych zdarzeń (FEL) oparta na posortowanej liście liniowej O(n).
 * Służy jako punkt odniesienia w testach wydajnościowych względem domyślnego kopca binarnego O(log n).
 */
public class LinearListFutureEventList extends FutureEventList {
    private final LinkedList<Event> list = new LinkedList<>();

    @Override
    public void enqueue(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("Cannot enqueue null event");
        }
        // Liniowe przeszukiwanie punktu wstawienia: O(n)
        ListIterator<Event> it = list.listIterator();
        while (it.hasNext()) {
            if (it.next().getTimestamp() > event.getTimestamp()) {
                it.previous();
                it.add(event);
                return;
            }
        }
        list.add(event);
    }

    @Override
    public Event dequeue() {
        return list.poll();
    }

    @Override
    public Event peek() {
        return list.peek();
    }

    @Override
    public boolean isEmpty() {
        return list.isEmpty();
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public void clear() {
        list.clear();
    }
}
