package ru.practicum.ewm.request.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.request.exception.DependencyUnavailableException;

@Component
public class UserClientFallback implements FallbackFactory<UserClient> {
    private static final Logger log = LoggerFactory.getLogger(UserClientFallback.class);

    @Override
    public UserClient create(Throwable cause) {
        return userId -> {
            FeignConfiguration.rethrowBusiness(cause);
            log.warn("user-service is unavailable while reading user id={}", userId, cause);
            throw new DependencyUnavailableException("user-service is unavailable", cause);
        };
    }
}
