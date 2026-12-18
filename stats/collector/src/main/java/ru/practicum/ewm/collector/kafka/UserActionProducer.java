package ru.practicum.ewm.collector.kafka;

import java.util.concurrent.TimeUnit;
import org.apache.avro.specific.SpecificRecordBase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.stats.avro.UserActionAvro;

@Component
public class UserActionProducer {
    private final KafkaTemplate<String, SpecificRecordBase> kafkaTemplate;

    private final String topic;

    public UserActionProducer(KafkaTemplate<String, SpecificRecordBase> kafkaTemplate,
            @Value("${collector.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void send(UserActionAvro action) {
        try {
            kafkaTemplate.send(topic, String.valueOf(action.getUserId()), action).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing a user action", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to publish a user action", exception);
        }
    }
}
