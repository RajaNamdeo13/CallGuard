package com.callguard.engine;

import com.callguard.domain.Models.CallEvent;
import java.util.*;

public final class ReorderBuffer {
    private final int window;
    private final Map<Long, CallEvent> pending = new TreeMap<>();
    private final Set<String> seenIds = new HashSet<>();
    private long nextSequence = 1;
    private int duplicates;
    private int late;

    public ReorderBuffer(int window) { this.window = Math.max(1, window); }
    public synchronized List<CallEvent> accept(CallEvent event) {
        if (!seenIds.add(event.eventId()) || pending.containsKey(event.sequenceNumber())) { duplicates++; return List.of(); }
        if (event.sequenceNumber() < nextSequence || event.sequenceNumber() > nextSequence + window) { late++; return List.of(); }
        pending.put(event.sequenceNumber(), event);
        List<CallEvent> released = new ArrayList<>();
        while (pending.containsKey(nextSequence)) released.add(pending.remove(nextSequence++));
        return released;
    }
    public int duplicateCount() { return duplicates; }
    public int lateCount() { return late; }
}
