package ru.practicum.ewm.event.client;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.event.exception.DependencyUnavailableException;

@Slf4j
@Component
public class RequestCountFallback implements FallbackFactory<RequestCountClient> {

    @Override
    public RequestCountClient create(Throwable cause) {
        return new RequestCountClient() {
            @Override
            public List<ConfirmedCount> confirmedCounts(List<Long> eventIds) {
                FeignConfiguration.rethrowBusiness(cause);
                log.warn("request-service is unavailable, confirmed requests default to 0 for {} events",
                        eventIds == null ? 0 : eventIds.size(), cause);
                return List.of();
            }

            @Override
            public boolean hasConfirmed(long userId, long eventId) {
                FeignConfiguration.rethrowBusiness(cause);
                throw new DependencyUnavailableException("request-service is unavailable", cause);
            }
        };
    }
}
