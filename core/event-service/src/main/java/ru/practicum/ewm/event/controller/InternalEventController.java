package ru.practicum.ewm.event.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventSnapshot;
import ru.practicum.ewm.event.service.EventService;

@RestController
@RequestMapping("/internal/events")
public class InternalEventController {
    private final EventService eventService;

    public InternalEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/{eventId}")
    public EventSnapshot snapshot(@PathVariable long eventId) {
        return eventService.snapshot(eventId);
    }
}
