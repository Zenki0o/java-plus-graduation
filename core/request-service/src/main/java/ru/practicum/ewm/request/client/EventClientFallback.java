package ru.practicum.ewm.request.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.request.exception.DependencyUnavailableException;

@Component
public class EventClientFallback implements FallbackFactory<EventClient> {
    private static final Logger log = LoggerFactory.getLogger(EventClientFallback.class);

    @Override
    public EventClient create(Throwable cause) {
        return eventId -> {
            FeignConfiguration.rethrowBusiness(cause);
            log.warn("event-service is unavailable while reading event id={}", eventId, cause);
            throw new DependencyUnavailableException("event-service is unavailable", cause);
        };
    }
}
