package ru.practicum.ewm.analyzer.recommendation;

public record EventPair(long eventA, long eventB, double score) {
    public long other(long eventId) {
        return eventA == eventId ? eventB : eventA;
    }

    public boolean touches(long eventId) {
        return eventA == eventId || eventB == eventId;
    }
}
