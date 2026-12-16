package ru.practicum.ewm.event.client;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class RequestCountFallback implements FallbackFactory<RequestCountClient> {
    private static final Logger log = LoggerFactory.getLogger(RequestCountFallback.class);

    @Override
    public RequestCountClient create(Throwable cause) {
        return eventIds -> {
            FeignConfiguration.rethrowBusiness(cause);
            log.warn("request-service is unavailable, confirmed requests default to 0 for {} events",
                    eventIds == null ? 0 : eventIds.size(), cause);
            return List.of();
        };
    }
}
