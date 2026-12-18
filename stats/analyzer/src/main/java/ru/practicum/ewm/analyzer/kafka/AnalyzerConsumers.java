package ru.practicum.ewm.analyzer.kafka;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.analyzer.service.InteractionService;
import ru.practicum.ewm.stats.avro.EventSimilarityAvro;
import ru.practicum.ewm.stats.avro.UserActionAvro;

@Component
public class AnalyzerConsumers {
    private final KafkaPoller<UserActionAvro> actions;

    private final KafkaPoller<EventSimilarityAvro> similarities;

    public AnalyzerConsumers(InteractionService interactions,
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value("${analyzer.kafka.actions-topic}") String actionsTopic,
            @Value("${analyzer.kafka.actions-group}") String actionsGroup,
            @Value("${analyzer.kafka.similarity-topic}") String similarityTopic,
            @Value("${analyzer.kafka.similarity-group}") String similarityGroup,
            @Value("${analyzer.kafka.poll-timeout}") Duration pollTimeout) {
        this.actions = new KafkaPoller<>(bootstrapServers, actionsTopic, actionsGroup, "analyzer-actions",
                UserActionDeserializer.class, pollTimeout, interactions::saveAction);
        this.similarities = new KafkaPoller<>(bootstrapServers, similarityTopic, similarityGroup, "analyzer-similarity",
                EventSimilarityDeserializer.class, pollTimeout, interactions::saveSimilarity);
    }

    public KafkaPoller<UserActionAvro> actions() {
        return actions;
    }

    public KafkaPoller<EventSimilarityAvro> similarities() {
        return similarities;
    }
}
