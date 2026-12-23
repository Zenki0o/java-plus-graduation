package ru.practicum.ewm.event.service;

import feign.FeignException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.event.client.ConfirmedCount;
import ru.practicum.ewm.event.client.RemoteCalls;
import ru.practicum.ewm.event.client.RequestCountClient;
import ru.practicum.ewm.event.exception.DependencyUnavailableException;

@Component
public class ConfirmedRequestLookup {
    private final RequestCountClient requests;

    public ConfirmedRequestLookup(RequestCountClient requests) {
        this.requests = requests;
    }

    public Map<Long, Long> counts(Collection<Long> eventIds) {
        List<Long> ids = eventIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            List<ConfirmedCount> found = requests.confirmedCounts(ids);
            if (found == null || found.isEmpty()) {
                return Map.of();
            }
            return found.stream().collect(Collectors.toMap(ConfirmedCount::eventId, ConfirmedCount::count,
                    (left, right) -> left));
        } catch (DependencyUnavailableException exception) {
            return Map.of();
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    public boolean attended(long userId, long eventId) {
        try {
            return requests.hasConfirmed(userId, eventId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }
}
