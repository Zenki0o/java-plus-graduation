package ru.practicum.ewm.event.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.RecommendedEventDto;
import ru.practicum.ewm.event.service.EventService;

@RestController
@Validated
@RequestMapping("/events")
public class PublicEventController {
    private static final String DATE_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private static final String USER_HEADER = "X-EWM-USER-ID";

    private final EventService eventService;

    public PublicEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<EventShortDto> events(@RequestParam(required = false) String text,
            @RequestParam(required = false) List<Long> categories, @RequestParam(required = false) Boolean paid,
            @RequestParam(required = false) @DateTimeFormat(pattern = DATE_PATTERN) LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = DATE_PATTERN) LocalDateTime rangeEnd,
            @RequestParam(defaultValue = "false") boolean onlyAvailable, @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") @PositiveOrZero int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        return eventService.searchPublicEvents(text, categories, paid, rangeStart, rangeEnd, onlyAvailable, sort, from,
                size);
    }

    @GetMapping("/recommendations")
    public List<RecommendedEventDto> recommendations(@RequestHeader(USER_HEADER) long userId,
            @RequestParam(defaultValue = "10") @Positive int size) {
        return eventService.recommendations(userId, size);
    }

    @GetMapping("/{id}")
    public EventFullDto event(@PathVariable long id, @RequestHeader(USER_HEADER) long userId) {
        return eventService.getPublicEvent(id, userId);
    }

    @PutMapping("/{eventId}/like")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void like(@PathVariable long eventId, @RequestHeader(USER_HEADER) long userId) {
        eventService.like(userId, eventId);
    }
}
