package ru.practicum.stats.client;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface RecommendationsClient {
    List<ScoredEvent> recommendations(long userId, int maxResults);

    List<ScoredEvent> similarEvents(long eventId, long userId, int maxResults);

    Map<Long, Double> interactions(Collection<Long> eventIds);
}
