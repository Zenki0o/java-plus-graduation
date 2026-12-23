package ru.practicum.ewm.event.config;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import ru.practicum.ewm.grpc.stats.collector.UserActionControllerGrpc;
import ru.practicum.ewm.grpc.stats.dashboard.RecommendationsControllerGrpc;
import ru.practicum.stats.client.GrpcRecommendationsClient;
import ru.practicum.stats.client.GrpcUserActionClient;
import ru.practicum.stats.client.RecommendationsClient;
import ru.practicum.stats.client.UserActionClient;

@Configuration
@Profile("!test")
public class RecommendationClientsConfig {
    @GrpcClient("collector")
    private UserActionControllerGrpc.UserActionControllerBlockingStub collector;

    @GrpcClient("analyzer")
    private RecommendationsControllerGrpc.RecommendationsControllerBlockingStub analyzer;

    @Bean
    public UserActionClient userActionClient() {
        return new GrpcUserActionClient(collector);
    }

    @Bean
    public RecommendationsClient recommendationsClient() {
        return new GrpcRecommendationsClient(analyzer);
    }
}
