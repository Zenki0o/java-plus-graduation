package ru.practicum.ewm.collector.grpc;

import com.google.protobuf.Empty;
import com.google.protobuf.Timestamp;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.time.Instant;
import net.devh.boot.grpc.server.service.GrpcService;
import ru.practicum.ewm.collector.kafka.UserActionProducer;
import ru.practicum.ewm.grpc.stats.collector.UserActionControllerGrpc;
import ru.practicum.ewm.grpc.stats.message.ActionTypeProto;
import ru.practicum.ewm.grpc.stats.message.UserActionProto;
import ru.practicum.ewm.stats.avro.ActionTypeAvro;
import ru.practicum.ewm.stats.avro.UserActionAvro;

@GrpcService
public class UserActionGrpcController extends UserActionControllerGrpc.UserActionControllerImplBase {
    private final UserActionProducer producer;

    public UserActionGrpcController(UserActionProducer producer) {
        this.producer = producer;
    }

    @Override
    public void collectUserAction(UserActionProto request, StreamObserver<Empty> observer) {
        try {
            producer.send(toAvro(request));
            observer.onNext(Empty.getDefaultInstance());
            observer.onCompleted();
        } catch (IllegalArgumentException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        } catch (RuntimeException exception) {
            observer.onError(Status.UNAVAILABLE.withDescription("Kafka publication failed")
                    .withCause(exception)
                    .asRuntimeException());
        }
    }

    private UserActionAvro toAvro(UserActionProto request) {
        if (request.getUserId() <= 0 || request.getEventId() <= 0) {
            throw new IllegalArgumentException("user_id and event_id must be positive");
        }
        return UserActionAvro.newBuilder()
                .setUserId(request.getUserId())
                .setEventId(request.getEventId())
                .setActionType(action(request.getActionType()))
                .setTimestamp(timestamp(request.getTimestamp()))
                .build();
    }

    private ActionTypeAvro action(ActionTypeProto type) {
        return switch (type) {
            case ACTION_VIEW -> ActionTypeAvro.VIEW;
            case ACTION_REGISTER -> ActionTypeAvro.REGISTER;
            case ACTION_LIKE -> ActionTypeAvro.LIKE;
            case UNRECOGNIZED -> throw new IllegalArgumentException("Unknown action type");
        };
    }

    private Instant timestamp(Timestamp timestamp) {
        if (timestamp == null || (timestamp.getSeconds() == 0 && timestamp.getNanos() == 0)) {
            return Instant.now();
        }
        return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }
}
