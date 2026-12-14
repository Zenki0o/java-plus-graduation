package ru.practicum.ewm.main.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.practicum.stats.client.StatsClient;

@Configuration
public class StatsClientConfig {
    @Bean
    public StatsClient statsClient(DiscoveryClient discoveryClient,
            @Value("${ewm.stats-server.service-id:ewm-stats-service}") String serviceId) {
        return new StatsClient(discoveryClient, serviceId);
    }
}
