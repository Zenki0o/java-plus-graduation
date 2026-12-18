package ru.practicum.ewm.analyzer.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.Map;
import net.devh.boot.grpc.server.service.GrpcService;
import ru.practicum.ewm.analyzer.recommendation.ScoredEvent;
import ru.practicum.ewm.analyzer.service.InteractionService;
import ru.practicum.ewm.grpc.stats.dashboard.RecommendationsControllerGrpc;
import ru.practicum.ewm.grpc.stats.message.InteractionsCountRequestProto;
import ru.practicum.ewm.grpc.stats.message.RecommendedEventProto;
import ru.practicum.ewm.grpc.stats.message.SimilarEventsRequestProto;
import ru.practicum.ewm.grpc.stats.message.UserPredictionsRequestProto;

@GrpcService
public class RecommendationsGrpcController extends RecommendationsControllerGrpc.RecommendationsControllerImplBase {
    private final InteractionService interactions;

    public RecommendationsGrpcController(InteractionService interactions) {
        this.interactions = interactions;
    }

    @Override
    public void getRecommendationsForUser(UserPredictionsRequestProto request,
            StreamObserver<RecommendedEventProto> observer) {
        send(observer, () -> {
            for (ScoredEvent event : interactions.recommend(request.getUserId(), request.getMaxResults())) {
                observer.onNext(event(event.eventId(), event.score()));
            }
        });
    }

    @Override
    public void getSimilarEvents(SimilarEventsRequestProto request, StreamObserver<RecommendedEventProto> observer) {
        send(observer, () -> {
            for (ScoredEvent event : interactions.similar(request.getEventId(), request.getUserId(),
                    request.getMaxResults())) {
                observer.onNext(event(event.eventId(), event.score()));
            }
        });
    }

    @Override
    public void getInteractionsCount(InteractionsCountRequestProto request,
            StreamObserver<RecommendedEventProto> observer) {
        send(observer, () -> {
            for (Map.Entry<Long, Double> entry : interactions.interactionSums(request.getEventIdList()).entrySet()) {
                observer.onNext(event(entry.getKey(), entry.getValue()));
            }
        });
    }

    private void send(StreamObserver<RecommendedEventProto> observer, Runnable action) {
        try {
            action.run();
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INTERNAL.withDescription("Recommendation request failed")
                    .withCause(exception)
                    .asRuntimeException());
        }
    }

    private RecommendedEventProto event(long eventId, double score) {
        return RecommendedEventProto.newBuilder().setEventId(eventId).setScore(score).build();
    }
}
