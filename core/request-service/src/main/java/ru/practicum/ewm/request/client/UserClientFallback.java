package ru.practicum.ewm.request.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.request.exception.DependencyUnavailableException;

@Slf4j
@Component
public class UserClientFallback implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return userId -> {
            FeignConfiguration.rethrowBusiness(cause);
            log.warn("user-service is unavailable while reading user id={}", userId, cause);
            throw new DependencyUnavailableException("user-service is unavailable", cause);
        };
    }
}
