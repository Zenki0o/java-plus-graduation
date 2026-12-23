package ru.practicum.ewm.aggregator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Incremental item similarity.
 * similarity(A, B) = Smin(A, B) / sqrt(SA * SB).
 * A pair is recalculated only when the user has a weight for both events.
 */
public class SimilarityModel {
    private final Map<Long, Map<Long, Double>> weights = new HashMap<>();

    private final Map<Long, Double> sums = new HashMap<>();

    private final Map<Long, Map<Long, Double>> minSums = new HashMap<>();

    public List<SimilarityScore> accept(long userId, long eventId, double weight) {
        Map<Long, Double> eventWeights = weights.computeIfAbsent(eventId, id -> new HashMap<>());
        double oldWeight = eventWeights.getOrDefault(userId, 0.0);
        if (weight <= oldWeight) {
            return List.of();
        }
        eventWeights.put(userId, weight);
        sums.merge(eventId, weight - oldWeight, Double::sum);
        List<SimilarityScore> updated = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, Double>> other : weights.entrySet()) {
            long otherId = other.getKey();
            if (otherId == eventId) {
                continue;
            }
            Double otherWeight = other.getValue().get(userId);
            if (otherWeight == null) {
                continue;
            }
            double oldMin = Math.min(oldWeight, otherWeight);
            double newMin = Math.min(weight, otherWeight);
            double currentMin = minSum(eventId, otherId) + (newMin - oldMin);
            putMin(eventId, otherId, currentMin);
            updated.add(new SimilarityScore(Math.min(eventId, otherId), Math.max(eventId, otherId),
                    similarity(eventId, otherId, currentMin)));
        }
        return updated;
    }

    private double similarity(long eventA, long eventB, double minSum) {
        double left = sums.getOrDefault(eventA, 0.0);
        double right = sums.getOrDefault(eventB, 0.0);
        if (left <= 0.0 || right <= 0.0) {
            return 0.0;
        }
        return minSum / Math.sqrt(left * right);
    }

    private double minSum(long eventA, long eventB) {
        long first = Math.min(eventA, eventB);
        long second = Math.max(eventA, eventB);
        return minSums.getOrDefault(first, Map.of()).getOrDefault(second, 0.0);
    }

    private void putMin(long eventA, long eventB, double sum) {
        long first = Math.min(eventA, eventB);
        long second = Math.max(eventA, eventB);
        minSums.computeIfAbsent(first, id -> new HashMap<>()).put(second, sum);
    }
}
