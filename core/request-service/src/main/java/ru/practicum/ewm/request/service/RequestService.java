package ru.practicum.ewm.request.service;

import feign.FeignException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.request.client.EventClient;
import ru.practicum.ewm.request.client.RemoteCalls;
import ru.practicum.ewm.request.client.UserClient;
import ru.practicum.ewm.request.dto.ConfirmedCount;
import ru.practicum.ewm.request.dto.EventSnapshot;
import ru.practicum.ewm.request.dto.RequestDto;
import ru.practicum.ewm.request.dto.RequestStatusResult;
import ru.practicum.ewm.request.dto.RequestStatusUpdate;
import ru.practicum.ewm.request.exception.ApiException;
import ru.practicum.ewm.request.exception.DependencyUnavailableException;
import ru.practicum.ewm.request.model.ParticipationRequestEntity;
import ru.practicum.ewm.request.model.RequestStatus;
import ru.practicum.ewm.request.repository.ParticipationRequestRepository;
import ru.practicum.stats.client.UserActionClient;
import ru.practicum.stats.client.UserActionType;

@Slf4j
@Service
@Transactional(readOnly = true)
public class RequestService {
    private final ParticipationRequestRepository requests;

    private final EventClient events;

    private final UserClient users;

    private final UserActionClient actions;

    public RequestService(ParticipationRequestRepository requests, EventClient events, UserClient users,
            UserActionClient actions) {
        this.requests = requests;
        this.events = events;
        this.users = users;
        this.actions = actions;
    }

    @Transactional
    public RequestDto createRequest(long requesterId, long eventId) {
        requireUser(requesterId);
        EventSnapshot event = requireEvent(eventId);
        if (event.initiatorId().equals(requesterId)) {
            throw ApiException.conflict("Initiator cannot request own event");
        }
        if (!"PUBLISHED".equals(event.state())) {
            throw ApiException.conflict("Event is not published");
        }
        if (requests.existsByEventIdAndRequesterId(eventId, requesterId)) {
            throw ApiException.conflict("Request already exists");
        }
        long confirmed = requests.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
        if (event.participantLimit() > 0 && confirmed >= event.participantLimit()) {
            throw ApiException.conflict("Participant limit is reached");
        }
        ParticipationRequestEntity request = new ParticipationRequestEntity();
        request.setCreated(LocalDateTime.now());
        request.setEventId(eventId);
        request.setRequesterId(requesterId);
        request.setStatus(!Boolean.TRUE.equals(event.requestModeration()) || event.participantLimit() == 0
                ? RequestStatus.CONFIRMED : RequestStatus.PENDING);
        RequestDto saved = toDto(requests.save(request));
        actions.collect(requesterId, eventId, UserActionType.REGISTER);
        return saved;
    }

    public boolean hasConfirmed(long userId, long eventId) {
        return requests.existsByEventIdAndRequesterIdAndStatus(eventId, userId, RequestStatus.CONFIRMED);
    }

    public List<RequestDto> getRequestsByRequester(long requesterId) {
        ensureUser(requesterId);
        return requests.findByRequesterIdOrderByCreatedAsc(requesterId).stream().map(this::toDto).toList();
    }

    public List<RequestDto> getRequestsByEvent(long userId, long eventId) {
        EventSnapshot event = requireEvent(eventId);
        if (!event.initiatorId().equals(userId)) {
            throw ApiException.notFound("Event was not found for user");
        }
        return requests.findByEventIdOrderByCreatedAsc(eventId).stream().map(this::toDto).toList();
    }

    @Transactional
    public RequestDto cancelRequest(long userId, long requestId) {
        ParticipationRequestEntity request = request(requestId);
        if (!request.getRequesterId().equals(userId)) {
            throw ApiException.notFound("Request does not belong to user");
        }
        request.setStatus(RequestStatus.CANCELED);
        return toDto(request);
    }

    @Transactional
    public RequestStatusResult updateRequests(long userId, long eventId, RequestStatusUpdate update) {
        EventSnapshot event = requireEvent(eventId);
        if (!event.initiatorId().equals(userId)) {
            throw ApiException.notFound("Event was not found for user");
        }
        if (!"CONFIRMED".equals(update.status()) && !"REJECTED".equals(update.status())) {
            throw ApiException.badRequest("Status must be CONFIRMED or REJECTED");
        }
        List<RequestDto> confirmed = new ArrayList<>();
        List<RequestDto> rejected = new ArrayList<>();
        long alreadyConfirmed = requests.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
        if ("CONFIRMED".equals(update.status()) && event.participantLimit() > 0
                && alreadyConfirmed >= event.participantLimit()) {
            throw ApiException.conflict("Participant limit is reached");
        }
        for (Long id : update.requestIds()) {
            ParticipationRequestEntity request = request(id);
            if (!request.getEventId().equals(eventId) || request.getStatus() != RequestStatus.PENDING) {
                throw ApiException.conflict("Request is not pending for this event");
            }
            if ("REJECTED".equals(update.status())) {
                request.setStatus(RequestStatus.REJECTED);
                rejected.add(toDto(request));
            } else if (event.participantLimit() > 0 && alreadyConfirmed >= event.participantLimit()) {
                request.setStatus(RequestStatus.REJECTED);
                rejected.add(toDto(request));
            } else {
                request.setStatus(RequestStatus.CONFIRMED);
                confirmed.add(toDto(request));
                alreadyConfirmed++;
            }
        }
        return new RequestStatusResult(confirmed, rejected);
    }

    public List<ConfirmedCount> confirmedCounts(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> counts = requests.confirmedCounts(eventIds);
        return counts.entrySet().stream().map(entry -> new ConfirmedCount(entry.getKey(), entry.getValue())).toList();
    }

    private EventSnapshot requireEvent(long eventId) {
        try {
            return events.getEvent(eventId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private void requireUser(long userId) {
        try {
            users.getUser(userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private void ensureUser(long userId) {
        try {
            users.getUser(userId);
        } catch (DependencyUnavailableException exception) {
            log.warn("user-service is unavailable, local requests are returned for user id={}", userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private ParticipationRequestEntity request(long id) {
        return requests.findById(id).orElseThrow(() -> ApiException.notFound("Request with id=" + id + " was not found"));
    }

    private RequestDto toDto(ParticipationRequestEntity entity) {
        return new RequestDto(entity.getCreated(), entity.getEventId(), entity.getId(), entity.getRequesterId(),
                entity.getStatus().name());
    }
}
