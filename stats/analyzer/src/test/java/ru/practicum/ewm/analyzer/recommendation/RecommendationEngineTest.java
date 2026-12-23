package ru.practicum.ewm.analyzer.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.practicum.ewm.analyzer.recommendation.RecommendationEngine.Neighbor;

class RecommendationEngineTest {
    private final RecommendationEngine engine = new RecommendationEngine();

    @Test
    void predictsRatingFromNearestNeighbors() {
        double predicted = engine.predict(List.of(new Neighbor(0.9, 0.8), new Neighbor(0.7, 0.4),
                new Neighbor(0.6, 0.8)));
        assertThat(predicted).isCloseTo(0.6727, within(0.001));
    }

    @Test
    void dropsEventsTheUserAlreadyTouched() {
        List<ScoredEvent> similar = engine.similar(1L, Set.of(2L),
                List.of(new EventPair(1L, 2L, 0.9), new EventPair(1L, 3L, 0.4)), 10);
        assertThat(similar).containsExactly(new ScoredEvent(3L, 0.4));
    }
}
