package ru.practicum.ewm.event.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "request-service", fallbackFactory = RequestCountFallback.class)
public interface RequestCountClient {
    @PostMapping("/internal/requests/confirmed-counts")
    List<ConfirmedCount> confirmedCounts(@RequestBody List<Long> eventIds);
}
