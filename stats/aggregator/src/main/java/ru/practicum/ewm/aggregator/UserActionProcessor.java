package ru.practicum.ewm.aggregator;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.LongDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.aggregator.kafka.UserActionDeserializer;
import ru.practicum.ewm.stats.avro.EventSimilarityAvro;
import ru.practicum.ewm.stats.avro.UserActionAvro;

@Component
public class UserActionProcessor {
    private static final Logger log = LoggerFactory.getLogger(UserActionProcessor.class);

    private final KafkaTemplate<Long, SpecificRecordBase> producer;

    private final SimilarityModel model = new SimilarityModel();

    private final String bootstrapServers;

    private final String actionsTopic;

    private final String similarityTopic;

    private final String groupId;

    private final String clientId;

    private final Duration pollTimeout;

    private volatile KafkaConsumer<Long, UserActionAvro> consumer;

    public UserActionProcessor(KafkaTemplate<Long, SpecificRecordBase> producer,
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value("${aggregator.kafka.actions-topic}") String actionsTopic,
            @Value("${aggregator.kafka.similarity-topic}") String similarityTopic,
            @Value("${aggregator.kafka.group-id}") String groupId,
            @Value("${aggregator.kafka.client-id}") String clientId,
            @Value("${aggregator.kafka.poll-timeout}") Duration pollTimeout) {
        this.producer = producer;
        this.bootstrapServers = bootstrapServers;
        this.actionsTopic = actionsTopic;
        this.similarityTopic = similarityTopic;
        this.groupId = groupId;
        this.clientId = clientId;
        this.pollTimeout = pollTimeout;
    }

    public void start() {
        Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();
        KafkaConsumer<Long, UserActionAvro> kafkaConsumer = new KafkaConsumer<>(properties());
        consumer = kafkaConsumer;
        Runtime.getRuntime().addShutdownHook(new Thread(this::wakeup));
        try {
            kafkaConsumer.subscribe(List.of(actionsTopic));
            while (!Thread.currentThread().isInterrupted()) {
                ConsumerRecords<Long, UserActionAvro> records = kafkaConsumer.poll(pollTimeout);
                for (ConsumerRecord<Long, UserActionAvro> record : records) {
                    handle(record);
                    offsets.put(new TopicPartition(record.topic(), record.partition()),
                            new OffsetAndMetadata(record.offset() + 1));
                }
                if (!records.isEmpty()) {
                    kafkaConsumer.commitAsync(offsets, (committed, exception) -> {
                        if (exception != null) {
                            log.warn("Failed to commit offsets {}", committed, exception);
                        }
                    });
                }
            }
        } catch (WakeupException ignore) {
            log.info("Aggregator consumer stopped");
        } catch (Exception exception) {
            log.error("Aggregator failed while reading user actions", exception);
        } finally {
            try {
                producer.flush();
                if (!offsets.isEmpty()) {
                    kafkaConsumer.commitSync(offsets);
                }
            } finally {
                kafkaConsumer.close();
            }
        }
    }

    public void wakeup() {
        KafkaConsumer<Long, UserActionAvro> current = consumer;
        if (current != null) {
            current.wakeup();
        }
    }

    private void handle(ConsumerRecord<Long, UserActionAvro> record) {
        UserActionAvro action = record.value();
        if (action == null || action.getActionType() == null) {
            return;
        }
        List<SimilarityScore> scores = model.accept(action.getUserId(), action.getEventId(),
                ActionWeights.of(action.getActionType()));
        if (scores.isEmpty()) {
            return;
        }
        for (SimilarityScore score : scores) {
            EventSimilarityAvro message = EventSimilarityAvro.newBuilder()
                    .setEventA(score.eventA())
                    .setEventB(score.eventB())
                    .setScore(score.score())
                    .setTimestamp(action.getTimestamp())
                    .build();
            producer.send(similarityTopic, score.eventA(), message);
        }
        producer.flush();
    }

    private Properties properties() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        properties.put(ConsumerConfig.CLIENT_ID_CONFIG, clientId);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, LongDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, UserActionDeserializer.class);
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        properties.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 100);
        return properties;
    }
}
