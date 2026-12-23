package ru.practicum.stats.client;

import com.google.protobuf.Timestamp;
import java.time.Instant;
import java.util.Iterator;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import ru.practicum.ewm.grpc.stats.collector.UserActionControllerGrpc;
import ru.practicum.ewm.grpc.stats.message.ActionTypeProto;
import ru.practicum.ewm.grpc.stats.message.RecommendedEventProto;
import ru.practicum.ewm.grpc.stats.message.UserActionProto;

public class GrpcUserActionClient implements UserActionClient {
    private final UserActionControllerGrpc.UserActionControllerBlockingStub collector;

    public GrpcUserActionClient(UserActionControllerGrpc.UserActionControllerBlockingStub collector) {
        this.collector = collector;
    }

    @Override
    public void collect(long userId, long eventId, UserActionType type) {
        Instant now = Instant.now();
        UserActionProto request = UserActionProto.newBuilder()
                .setUserId(userId)
                .setEventId(eventId)
                .setActionType(action(type))
                .setTimestamp(Timestamp.newBuilder().setSeconds(now.getEpochSecond()).setNanos(now.getNano()).build())
                .build();
        collector.collectUserAction(request);
    }

    static Stream<RecommendedEventProto> asStream(Iterator<RecommendedEventProto> iterator) {
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(iterator, Spliterator.ORDERED), false);
    }

    private ActionTypeProto action(UserActionType type) {
        return switch (type) {
            case VIEW -> ActionTypeProto.ACTION_VIEW;
            case REGISTER -> ActionTypeProto.ACTION_REGISTER;
            case LIKE -> ActionTypeProto.ACTION_LIKE;
        };
    }
}
