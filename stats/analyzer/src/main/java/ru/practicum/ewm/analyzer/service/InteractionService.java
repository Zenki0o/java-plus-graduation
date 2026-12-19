package ru.practicum.ewm.analyzer.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.analyzer.model.EventSimilarityEntity;
import ru.practicum.ewm.analyzer.model.UserInteractionEntity;
import ru.practicum.ewm.analyzer.recommendation.EventPair;
import ru.practicum.ewm.analyzer.recommendation.RecommendationEngine;
import ru.practicum.ewm.analyzer.recommendation.ScoredEvent;
import ru.practicum.ewm.analyzer.recommendation.UserRating;
import ru.practicum.ewm.analyzer.repository.EventSimilarityRepository;
import ru.practicum.ewm.analyzer.repository.UserInteractionRepository;
import ru.practicum.ewm.stats.avro.ActionTypeAvro;
import ru.practicum.ewm.stats.avro.EventSimilarityAvro;
import ru.practicum.ewm.stats.avro.UserActionAvro;

@Service
@Transactional
public class InteractionService {
    private final UserInteractionRepository interactions;

    private final EventSimilarityRepository similarities;

    private final RecommendationEngine recommendations;

    private final int neighbors;

    public InteractionService(UserInteractionRepository interactions, EventSimilarityRepository similarities,
            RecommendationEngine recommendations,
            @Value("${analyzer.recommendation.neighbors:10}") int neighbors) {
        this.interactions = interactions;
        this.similarities = similarities;
        this.recommendations = recommendations;
        this.neighbors = neighbors;
    }

    public void saveAction(UserActionAvro action) {
        double weight = weight(action.getActionType());
        UserInteractionEntity entity = interactions.findByUserIdAndEventId(action.getUserId(), action.getEventId())
                .orElseGet(UserInteractionEntity::new);
        if (entity.getId() != null && weight <= entity.getWeight()) {
            return;
        }
        entity.setUserId(action.getUserId());
        entity.setEventId(action.getEventId());
        entity.setWeight(weight);
        entity.setActedAt(action.getTimestamp() == null ? Instant.now() : action.getTimestamp());
        interactions.save(entity);
    }

    public void saveSimilarity(EventSimilarityAvro similarity) {
        long first = Math.min(similarity.getEventA(), similarity.getEventB());
        long second = Math.max(similarity.getEventA(), similarity.getEventB());
        if (first == second) {
            return;
        }
        EventSimilarityEntity entity = similarities.findByEventAAndEventB(first, second)
                .orElseGet(EventSimilarityEntity::new);
        entity.setEventA(first);
        entity.setEventB(second);
        entity.setScore(similarity.getScore());
        entity.setUpdatedAt(similarity.getTimestamp() == null ? Instant.now() : similarity.getTimestamp());
        similarities.save(entity);
    }

    @Transactional(readOnly = true)
    public List<ScoredEvent> similar(long eventId, long userId, int limit) {
        Set<Long> excluded = new HashSet<>(interactions.findEventIdsByUserId(userId));
        List<EventPair> pairs = similarities.findByEvent(eventId).stream().map(this::pair).toList();
        return recommendations.similar(eventId, excluded, pairs, limit);
    }

    @Transactional(readOnly = true)
    public List<ScoredEvent> recommend(long userId, int limit) {
        List<UserInteractionEntity> all = interactions.findByUserIdOrderByActedAtDesc(userId);
        if (all.isEmpty() || limit <= 0) {
            return List.of();
        }
        List<UserRating> ratings = all.stream().map(item -> new UserRating(item.getEventId(), item.getWeight())).toList();
        List<UserRating> recent = ratings.stream().limit(limit).toList();
        List<Long> recentIds = recent.stream().map(UserRating::eventId).toList();
        List<EventPair> recentPairs = similarities.findTouching(recentIds).stream().map(this::pair).toList();
        List<ScoredEvent> ranked = recommendations.recommend(recent, ratings, recentPairs, List.of(), limit,
                neighbors);
        if (ranked.isEmpty()) {
            return List.of();
        }
        List<Long> candidateIds = ranked.stream().map(ScoredEvent::eventId).toList();
        List<EventPair> candidatePairs = similarities.findTouching(candidateIds).stream().map(this::pair).toList();
        return recommendations.recommend(recent, ratings, recentPairs, candidatePairs, limit, neighbors);
    }

    @Transactional(readOnly = true)
    public Map<Long, Double> interactionSums(List<Long> eventIds) {
        Map<Long, Double> sums = new HashMap<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return sums;
        }
        for (Long eventId : eventIds) {
            sums.put(eventId, 0.0);
        }
        for (Object[] row : interactions.sumWeights(eventIds)) {
            sums.put(((Number) row[0]).longValue(), ((Number) row[1]).doubleValue());
        }
        return sums;
    }

    private EventPair pair(EventSimilarityEntity entity) {
        return new EventPair(entity.getEventA(), entity.getEventB(), entity.getScore());
    }

    static double weight(ActionTypeAvro type) {
        return switch (type) {
            case VIEW -> 0.4;
            case REGISTER -> 0.8;
            case LIKE -> 1.0;
        };
    }
}
