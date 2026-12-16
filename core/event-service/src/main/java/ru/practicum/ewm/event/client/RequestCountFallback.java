package ru.practicum.ewm.event.client;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RequestCountFallback implements FallbackFactory<RequestCountClient> {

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
