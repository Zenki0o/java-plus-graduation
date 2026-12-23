package ru.practicum.ewm.event.service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.practicum.ewm.event.model.EventEntity;
import ru.practicum.stats.client.RecommendationsClient;
import ru.practicum.stats.client.UserActionClient;
import ru.practicum.stats.client.UserActionType;

@Service
public class EventStatisticsService {
    private static final Logger log = LoggerFactory.getLogger(EventStatisticsService.class);

    private final RecommendationsClient recommendations;

    private final UserActionClient actions;

    public EventStatisticsService(RecommendationsClient recommendations, UserActionClient actions) {
        this.recommendations = recommendations;
        this.actions = actions;
    }

    public Map<Long, Double> ratings(Collection<EventEntity> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        try {
            return recommendations.interactions(list.stream().map(EventEntity::getId).toList());
        } catch (RuntimeException exception) {
            log.warn("Recommendation service is unavailable, ratings default to 0", exception);
            return list.stream().collect(Collectors.toMap(EventEntity::getId, event -> 0.0, (left, right) -> left));
        }
    }

    public void view(long userId, long eventId) {
        send(userId, eventId, UserActionType.VIEW);
    }

    public void like(long userId, long eventId) {
        actions.collect(userId, eventId, UserActionType.LIKE);
    }

    private void send(long userId, long eventId, UserActionType type) {
        try {
            actions.collect(userId, eventId, type);
        } catch (RuntimeException exception) {
            log.warn("Could not publish {} for user {} and event {}", type, userId, eventId, exception);
        }
    }
}
