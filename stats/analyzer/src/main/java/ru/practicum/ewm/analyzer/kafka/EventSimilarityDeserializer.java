package ru.practicum.ewm.analyzer.kafka;

import ru.practicum.ewm.kafka.serializer.BaseAvroDeserializer;
import ru.practicum.ewm.stats.avro.EventSimilarityAvro;

public class EventSimilarityDeserializer extends BaseAvroDeserializer<EventSimilarityAvro> {
    public EventSimilarityDeserializer() {
        super(EventSimilarityAvro.getClassSchema());
    }
}
