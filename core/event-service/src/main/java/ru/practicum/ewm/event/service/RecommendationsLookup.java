package ru.practicum.ewm.event.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.practicum.stats.client.RecommendationsClient;
import ru.practicum.stats.client.ScoredEvent;

@Component
public class RecommendationsLookup {
    private static final Logger log = LoggerFactory.getLogger(RecommendationsLookup.class);

    private final RecommendationsClient recommendations;

    public RecommendationsLookup(RecommendationsClient recommendations) {
        this.recommendations = recommendations;
    }

    public List<ScoredEvent> forUser(long userId, int size) {
        try {
            List<ScoredEvent> found = recommendations.recommendations(userId, size);
            return found == null ? List.of() : found;
        } catch (RuntimeException exception) {
            log.warn("Recommendation service is unavailable for user {}", userId, exception);
            return List.of();
        }
    }
}
