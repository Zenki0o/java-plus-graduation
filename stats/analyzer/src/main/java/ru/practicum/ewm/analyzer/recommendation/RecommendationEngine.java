package ru.practicum.ewm.analyzer.recommendation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecommendationEngine {
    private RecommendationEngine() {
    }

    public static double predict(List<Neighbor> neighbors) {
        double weighted = 0.0;
        double similarities = 0.0;
        for (Neighbor neighbor : neighbors) {
            if (neighbor.similarity() <= 0.0) {
                continue;
            }
            weighted += neighbor.similarity() * neighbor.rating();
            similarities += neighbor.similarity();
        }
        if (similarities == 0.0) {
            return 0.0;
        }
        return weighted / similarities;
    }

    public static List<ScoredEvent> similar(long eventId, Set<Long> excluded, List<EventPair> pairs, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return pairs.stream()
                .filter(pair -> pair.touches(eventId))
                .map(pair -> new ScoredEvent(pair.other(eventId), pair.score()))
                .filter(scored -> scored.eventId() != eventId && !excluded.contains(scored.eventId()))
                .sorted(Comparator.comparingDouble(ScoredEvent::score).reversed())
                .limit(limit)
                .toList();
    }

    public static List<ScoredEvent> recommend(List<UserRating> recent, List<UserRating> all, List<EventPair> recentPairs,
            List<EventPair> candidatePairs, int limit, int neighbors) {
        if (recent.isEmpty() || limit <= 0) {
            return List.of();
        }
        Set<Long> seen = all.stream().map(UserRating::eventId).collect(java.util.stream.Collectors.toSet());
        Set<Long> recentIds = recent.stream().map(UserRating::eventId).collect(java.util.stream.Collectors.toSet());
        Map<Long, Double> best = new HashMap<>();
        for (EventPair pair : recentPairs) {
            long known = recentIds.contains(pair.eventA()) ? pair.eventA()
                    : recentIds.contains(pair.eventB()) ? pair.eventB() : -1L;
            if (known < 0) {
                continue;
            }
            long candidate = pair.other(known);
            if (seen.contains(candidate) || candidate == known) {
                continue;
            }
            best.merge(candidate, pair.score(), Math::max);
        }
        List<Long> top = best.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
        Map<Long, Double> ratings = new HashMap<>();
        for (UserRating rating : all) {
            ratings.put(rating.eventId(), rating.weight());
        }
        List<ScoredEvent> predicted = new ArrayList<>();
        for (Long candidate : top) {
            List<Neighbor> nearest = candidatePairs.stream()
                    .filter(pair -> pair.touches(candidate))
                    .map(pair -> pair.other(candidate))
                    .filter(ratings::containsKey)
                    .map(eventId -> neighbor(candidate, eventId, ratings.get(eventId), candidatePairs))
                    .sorted(Comparator.comparingDouble(Neighbor::similarity).reversed())
                    .limit(Math.max(neighbors, 1))
                    .toList();
            predicted.add(new ScoredEvent(candidate, predict(nearest)));
        }
        predicted.sort(Comparator.comparingDouble(ScoredEvent::score).reversed());
        return predicted;
    }

    private static Neighbor neighbor(long candidate, long eventId, double rating, List<EventPair> pairs) {
        double similarity = pairs.stream()
                .filter(pair -> pair.touches(candidate) && pair.touches(eventId))
                .mapToDouble(EventPair::score)
                .findFirst()
                .orElse(0.0);
        return new Neighbor(similarity, rating);
    }

    public record Neighbor(double similarity, double rating) {
    }
}
