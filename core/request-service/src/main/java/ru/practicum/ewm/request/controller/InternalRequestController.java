package ru.practicum.ewm.request.controller;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.request.dto.ConfirmedCount;
import ru.practicum.ewm.request.service.RequestService;

@RestController
@RequestMapping("/internal/requests")
public class InternalRequestController {
    private final RequestService requestService;

    public InternalRequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping("/confirmed-counts")
    public List<ConfirmedCount> confirmedCounts(@RequestBody List<Long> eventIds) {
        return requestService.confirmedCounts(eventIds);
    }
}
