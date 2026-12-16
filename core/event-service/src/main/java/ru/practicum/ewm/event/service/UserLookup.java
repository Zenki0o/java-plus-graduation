package ru.practicum.ewm.event.service;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.event.client.RemoteCalls;
import ru.practicum.ewm.event.client.UserClient;
import ru.practicum.ewm.event.dto.UserShortDto;
import ru.practicum.ewm.event.exception.DependencyUnavailableException;

@Component
public class UserLookup {
    private static final Logger log = LoggerFactory.getLogger(UserLookup.class);

    private final UserClient users;

    public UserLookup(UserClient users) {
        this.users = users;
    }

    public UserShortDto require(long userId) {
        try {
            return users.getUser(userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    public void ensurePresent(long userId) {
        try {
            users.getUser(userId);
        } catch (DependencyUnavailableException exception) {
            log.warn("user-service is unavailable, event read continues for initiator id={}", userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }
}
