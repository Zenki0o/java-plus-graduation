package ru.practicum.ewm.analyzer.kafka;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaPoller<T> implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(KafkaPoller.class);

    private final String bootstrapServers;

    private final String topic;

    private final String groupId;

    private final String clientId;

    private final Class<?> deserializer;

    private final Duration pollTimeout;

    private final RecordHandler<T> handler;

    private volatile boolean running = true;

    private volatile KafkaConsumer<String, T> consumer;

    public KafkaPoller(String bootstrapServers, String topic, String groupId, String clientId, Class<?> deserializer,
            Duration pollTimeout, RecordHandler<T> handler) {
        this.bootstrapServers = bootstrapServers;
        this.topic = topic;
        this.groupId = groupId;
        this.clientId = clientId;
        this.deserializer = deserializer;
        this.pollTimeout = pollTimeout;
        this.handler = handler;
    }

    @Override
    public void run() {
        KafkaConsumer<String, T> kafkaConsumer = new KafkaConsumer<>(properties());
        consumer = kafkaConsumer;
        try {
            kafkaConsumer.subscribe(List.of(topic));
            while (running) {
                ConsumerRecords<String, T> records = kafkaConsumer.poll(pollTimeout);
                for (ConsumerRecord<String, T> record : records) {
                    TopicPartition partition = new TopicPartition(record.topic(), record.partition());
                    try {
                        if (record.value() != null) {
                            handler.handle(record.value());
                        }
                        kafkaConsumer.commitSync(Map.of(partition, new OffsetAndMetadata(record.offset() + 1)));
                    } catch (RuntimeException exception) {
                        log.error("Failed to handle a record at offset {}, it will be read again", record.offset(),
                                exception);
                        kafkaConsumer.seek(partition, record.offset());
                        pause();
                        break;
                    }
                }
            }
        } catch (WakeupException ignore) {
            log.info("Consumer {} stopped", clientId);
        } catch (Exception exception) {
            log.error("Consumer {} failed", clientId, exception);
        } finally {
            kafkaConsumer.close();
        }
    }

    public void wakeup() {
        running = false;
        KafkaConsumer<String, T> current = consumer;
        if (current != null) {
            current.wakeup();
        }
    }

    private void pause() {
        try {
            Thread.sleep(pollTimeout);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            running = false;
        }
    }

    private Properties properties() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        properties.put(ConsumerConfig.CLIENT_ID_CONFIG, clientId);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, deserializer);
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        properties.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 20);
        return properties;
    }

    @FunctionalInterface
    public interface RecordHandler<T> {
        void handle(T value);
    }
}
