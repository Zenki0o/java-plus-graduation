package ru.practicum.ewm.event.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "request-service", fallbackFactory = RequestCountFallback.class)
public interface RequestCountClient {
    @PostMapping("/internal/requests/confirmed-counts")
    List<ConfirmedCount> confirmedCounts(@RequestBody List<Long> eventIds);

    @GetMapping("/internal/requests/confirmed")
    boolean hasConfirmed(@RequestParam("userId") long userId, @RequestParam("eventId") long eventId);
}
