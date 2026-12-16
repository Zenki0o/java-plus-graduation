package ru.practicum.ewm.comment.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.comment.exception.DependencyUnavailableException;

@Slf4j
@Component
public class EventClientFallback implements FallbackFactory<EventClient> {

    @Override
    public EventClient create(Throwable cause) {
        return eventId -> {
            FeignConfiguration.rethrowBusiness(cause);
            log.warn("event-service is unavailable while reading event id={}", eventId, cause);
            throw new DependencyUnavailableException("event-service is unavailable", cause);
        };
    }
}
