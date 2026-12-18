package ru.practicum.ewm.aggregator.kafka;

import ru.practicum.ewm.kafka.serializer.BaseAvroDeserializer;
import ru.practicum.ewm.stats.avro.UserActionAvro;

public class UserActionDeserializer extends BaseAvroDeserializer<UserActionAvro> {
    public UserActionDeserializer() {
        super(UserActionAvro.getClassSchema());
    }
}
