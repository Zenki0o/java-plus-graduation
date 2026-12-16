package ru.practicum.ewm.request.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.request.dto.RequestDto;
import ru.practicum.ewm.request.dto.RequestStatusResult;
import ru.practicum.ewm.request.dto.RequestStatusUpdate;
import ru.practicum.ewm.request.service.RequestService;

@RestController
@Validated
@RequestMapping("/users/{userId}")
public class PrivateRequestController {
    private final RequestService requestService;

    public PrivateRequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping("/events/{eventId}/requests")
    public List<RequestDto> eventRequests(@PathVariable long userId, @PathVariable long eventId) {
        return requestService.getRequestsByEvent(userId, eventId);
    }

    @PatchMapping("/events/{eventId}/requests")
    public RequestStatusResult updateRequests(@PathVariable long userId, @PathVariable long eventId,
            @Valid @RequestBody RequestStatusUpdate update) {
        return requestService.updateRequests(userId, eventId, update);
    }

    @GetMapping("/requests")
    public List<RequestDto> requests(@PathVariable long userId) {
        return requestService.getRequestsByRequester(userId);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestDto createRequest(@PathVariable long userId, @RequestParam long eventId) {
        return requestService.createRequest(userId, eventId);
    }

    @PatchMapping("/requests/{requestId}/cancel")
    public RequestDto cancelRequest(@PathVariable long userId, @PathVariable long requestId) {
        return requestService.cancelRequest(userId, requestId);
    }
}
