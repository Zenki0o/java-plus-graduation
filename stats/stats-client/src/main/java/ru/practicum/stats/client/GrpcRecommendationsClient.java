package ru.practicum.stats.client;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ru.practicum.ewm.grpc.stats.dashboard.RecommendationsControllerGrpc;
import ru.practicum.ewm.grpc.stats.message.InteractionsCountRequestProto;
import ru.practicum.ewm.grpc.stats.message.SimilarEventsRequestProto;
import ru.practicum.ewm.grpc.stats.message.UserPredictionsRequestProto;

public class GrpcRecommendationsClient implements RecommendationsClient {
    private final RecommendationsControllerGrpc.RecommendationsControllerBlockingStub analyzer;

    public GrpcRecommendationsClient(RecommendationsControllerGrpc.RecommendationsControllerBlockingStub analyzer) {
        this.analyzer = analyzer;
    }

    @Override
    public List<ScoredEvent> recommendations(long userId, int maxResults) {
        UserPredictionsRequestProto request = UserPredictionsRequestProto.newBuilder()
                .setUserId(userId)
                .setMaxResults(maxResults)
                .build();
        return GrpcUserActionClient.asStream(analyzer.getRecommendationsForUser(request))
                .map(event -> new ScoredEvent(event.getEventId(), event.getScore()))
                .toList();
    }

    @Override
    public List<ScoredEvent> similarEvents(long eventId, long userId, int maxResults) {
        SimilarEventsRequestProto request = SimilarEventsRequestProto.newBuilder()
                .setEventId(eventId)
                .setUserId(userId)
                .setMaxResults(maxResults)
                .build();
        return GrpcUserActionClient.asStream(analyzer.getSimilarEvents(request))
                .map(event -> new ScoredEvent(event.getEventId(), event.getScore()))
                .toList();
    }

    @Override
    public Map<Long, Double> interactions(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Map.of();
        }
        InteractionsCountRequestProto request = InteractionsCountRequestProto.newBuilder()
                .addAllEventId(eventIds)
                .build();
        Map<Long, Double> sums = new LinkedHashMap<>();
        GrpcUserActionClient.asStream(analyzer.getInteractionsCount(request))
                .forEach(event -> sums.put(event.getEventId(), event.getScore()));
        return sums;
    }
}
