package ru.practicum.ewm.kafka.serializer;

import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.Deserializer;

public class BaseAvroDeserializer<T extends SpecificRecordBase> implements Deserializer<T> {
    private final DecoderFactory decoderFactory;

    private final SpecificDatumReader<T> reader;

    public BaseAvroDeserializer(Schema schema) {
        this.decoderFactory = DecoderFactory.get();
        this.reader = new SpecificDatumReader<>(schema);
    }

    @Override
    public T deserialize(String topic, byte[] data) {
        if (data == null) {
            return null;
        }
        try {
            return reader.read(null, decoderFactory.binaryDecoder(data, null));
        } catch (IOException | RuntimeException exception) {
            throw new SerializationException("Failed to deserialize Avro from topic " + topic, exception);
        }
    }
}
