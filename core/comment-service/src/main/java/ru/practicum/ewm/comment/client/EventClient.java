package ru.practicum.ewm.comment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ru.practicum.ewm.comment.dto.EventSnapshot;

@FeignClient(name = "event-service", fallbackFactory = EventClientFallback.class)
public interface EventClient {
    @GetMapping("/internal/events/{eventId}")
    EventSnapshot getEvent(@PathVariable("eventId") long eventId);
}
