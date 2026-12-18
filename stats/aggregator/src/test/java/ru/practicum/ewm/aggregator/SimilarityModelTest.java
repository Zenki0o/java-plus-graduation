package ru.practicum.ewm.aggregator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class SimilarityModelTest {
    @Test
    void updatesOnlyPairsTheUserSharesAndKeepsTheMaximumWeight() {
        SimilarityModel model = new SimilarityModel();
        model.accept(1L, 1L, ActionWeights.LIKE);
        model.accept(1L, 3L, ActionWeights.VIEW);
        model.accept(2L, 1L, ActionWeights.LIKE);
        model.accept(2L, 2L, ActionWeights.REGISTER);
        model.accept(2L, 4L, ActionWeights.VIEW);
        model.accept(3L, 2L, ActionWeights.LIKE);
        model.accept(3L, 3L, ActionWeights.VIEW);
        model.accept(4L, 1L, ActionWeights.REGISTER);
        model.accept(4L, 4L, ActionWeights.VIEW);
        model.accept(5L, 2L, ActionWeights.LIKE);
        model.accept(5L, 3L, ActionWeights.LIKE);
        model.accept(5L, 4L, ActionWeights.VIEW);

        assertThat(model.accept(4L, 1L, ActionWeights.VIEW)).isEmpty();

        SimilarityScore updated = model.accept(4L, 1L, ActionWeights.LIKE).stream()
                .filter(score -> score.eventA() == 1L && score.eventB() == 4L)
                .findFirst()
                .orElseThrow();
        assertThat(updated.score()).isCloseTo(0.421, within(0.001));
    }

    @Test
    void ordersEventIdsAndSkipsAPairTheUserDoesNotShare() {
        SimilarityModel model = new SimilarityModel();
        model.accept(1L, 5L, ActionWeights.LIKE);
        model.accept(2L, 2L, ActionWeights.LIKE);
        model.accept(2L, 5L, ActionWeights.REGISTER);

        assertThat(model.accept(1L, 2L, ActionWeights.VIEW))
                .singleElement()
                .satisfies(score -> {
                    assertThat(score.eventA()).isEqualTo(2L);
                    assertThat(score.eventB()).isEqualTo(5L);
                });
    }
}
