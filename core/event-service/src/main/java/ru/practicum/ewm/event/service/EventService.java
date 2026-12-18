package ru.practicum.ewm.event.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventRequest;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.EventSnapshot;
import ru.practicum.ewm.event.dto.EventUpdate;
import ru.practicum.ewm.event.dto.RecommendedEventDto;
import ru.practicum.ewm.event.exception.ApiException;
import ru.practicum.ewm.event.mapper.DtoMapper;
import ru.practicum.ewm.event.model.EventEntity;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.event.repository.OffsetPageRequest;

@Service
@Transactional(readOnly = true)
public class EventService {
    private final EventRepository events;

    private final EntityResolver entities;

    private final DtoMapper mapper;

    private final EventStatisticsService statistics;

    private final ConfirmedRequestLookup confirmedRequests;

    private final UserLookup users;

    private final RecommendationsLookup recommendations;

    public EventService(EventRepository events, EntityResolver entities, DtoMapper mapper,
            EventStatisticsService statistics, ConfirmedRequestLookup confirmedRequests, UserLookup users,
            RecommendationsLookup recommendations) {
        this.events = events;
        this.entities = entities;
        this.mapper = mapper;
        this.statistics = statistics;
        this.confirmedRequests = confirmedRequests;
        this.users = users;
        this.recommendations = recommendations;
    }

    @Transactional
    public EventFullDto createEvent(long userId, EventRequest request) {
        validateEventDate(request.eventDate());
        EventEntity event = mapper.newEvent(request, users.require(userId), entities.category(request.category()));
        return toFull(events.save(event));
    }

    public EventFullDto getUserEvent(long userId, long eventId) {
        return toFull(entities.ownedEvent(userId, eventId));
    }

    @Transactional
    public EventFullDto updateUserEvent(long userId, long eventId, EventUpdate update) {
        EventEntity event = entities.ownedEvent(userId, eventId);
        if (event.getState() == EventState.PUBLISHED) {
            throw ApiException.conflict("Published event cannot be changed");
        }
        applyUpdate(event, update);
        if (update.stateAction() != null) {
            switch (update.stateAction()) {
                case SEND_TO_REVIEW -> event.setState(EventState.PENDING);
                case CANCEL_REVIEW -> event.setState(EventState.CANCELED);
                default -> throw ApiException.badRequest("Unknown user stateAction");
            }
        }
        return toFull(event);
    }

    @Transactional
    public EventFullDto updateAdminEvent(long eventId, EventUpdate update) {
        EventEntity event = entities.event(eventId);
        applyUpdate(event, update);
        if (update.stateAction() != null) {
            switch (update.stateAction()) {
                case PUBLISH_EVENT -> {
                    if (event.getState() != EventState.PENDING) {
                        throw ApiException.conflict("Only pending events can be published");
                    }
                    event.setState(EventState.PUBLISHED);
                    event.setPublishedOn(LocalDateTime.now());
                }
                case REJECT_EVENT -> {
                    if (event.getState() == EventState.PUBLISHED) {
                        throw ApiException.conflict("Published event cannot be rejected");
                    }
                    event.setState(EventState.CANCELED);
                }
                default -> throw ApiException.badRequest("Unknown admin stateAction");
            }
        }
        return toFull(event);
    }

    public EventFullDto getPublicEvent(long id, long userId) {
        EventEntity event = entities.event(id);
        if (event.getState() != EventState.PUBLISHED) {
            throw ApiException.notFound("Published event was not found");
        }
        statistics.view(userId, id);
        return toFull(event);
    }

    public void like(long userId, long eventId) {
        EventEntity event = entities.event(eventId);
        if (event.getState() != EventState.PUBLISHED) {
            throw ApiException.notFound("Published event was not found");
        }
        if (!confirmedRequests.attended(userId, eventId)) {
            throw ApiException.badRequest("User can like only attended events");
        }
        statistics.like(userId, eventId);
    }

    public List<RecommendedEventDto> recommendations(long userId, int size) {
        return recommendations.forUser(userId, size).stream()
                .map(event -> new RecommendedEventDto(event.eventId(), event.score()))
                .toList();
    }

    public List<EventShortDto> getUserEvents(long userId, int from, int size) {
        users.ensurePresent(userId);
        List<EventEntity> all = events.findAll((root, query, cb) -> cb.equal(root.get("initiatorId"), userId),
                new OffsetPageRequest(from, size, Sort.by("id").descending())).getContent();
        return toShort(all);
    }

    public List<EventFullDto> searchAdminEvents(List<Long> usersFilter, List<String> states, List<Long> categoryIds,
            LocalDateTime rangeStart, LocalDateTime rangeEnd, int from, int size) {
        Specification<EventEntity> spec = (root, query, cb) -> cb.conjunction();
        if (usersFilter != null && !usersFilter.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("initiatorId").in(usersFilter));
        }
        if (states != null && !states.isEmpty()) {
            List<EventState> parsed = states.stream().map(EventState::from).toList();
            spec = spec.and((root, query, cb) -> root.get("state").in(parsed));
        }
        if (categoryIds != null && !categoryIds.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("category").get("id").in(categoryIds));
        }
        if (rangeStart != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("eventDate"), rangeStart));
        }
        if (rangeEnd != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("eventDate"), rangeEnd));
        }
        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
            throw ApiException.badRequest("rangeStart must not be after rangeEnd");
        }
        return toFull(events.findAll(spec, new OffsetPageRequest(from, size, Sort.by("eventDate"))).getContent());
    }

    public List<EventShortDto> searchPublicEvents(String text, List<Long> categoryIds, Boolean paid,
            LocalDateTime rangeStart, LocalDateTime rangeEnd, boolean onlyAvailable, String sort, int from, int size) {
        LocalDateTime start = rangeStart == null ? LocalDateTime.now() : rangeStart;
        LocalDateTime end = rangeEnd == null ? LocalDateTime.of(9999, 12, 31, 23, 59) : rangeEnd;
        if (start.isAfter(end)) {
            throw ApiException.badRequest("rangeStart must not be after rangeEnd");
        }
        if (sort != null && !sort.equals("EVENT_DATE") && !sort.equals("VIEWS")) {
            throw ApiException.badRequest("sort must be EVENT_DATE or VIEWS");
        }
        Specification<EventEntity> spec = (root, query, cb) -> cb.equal(root.get("state"), EventState.PUBLISHED);
        if (text != null && !text.isBlank()) {
            String pattern = "%" + text.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(cb.like(cb.lower(root.get("annotation")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)));
        }
        if (categoryIds != null && !categoryIds.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("category").get("id").in(categoryIds));
        }
        if (paid != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("paid"), paid));
        }
        spec = spec.and((root, query, cb) -> cb.between(root.get("eventDate"), start, end));
        List<EventEntity> found = events.findAll(spec);
        Map<Long, Long> confirmed = confirmed(found);
        Map<Long, Double> ratings = statistics.ratings(found);
        List<EventShortDto> result = found.stream()
                .filter(event -> !onlyAvailable || event.getParticipantLimit() == 0
                        || confirmed.getOrDefault(event.getId(), 0L) < event.getParticipantLimit())
                .map(event -> mapper.shortDto(event, confirmed.getOrDefault(event.getId(), 0L),
                        ratings.getOrDefault(event.getId(), 0.0)))
                .collect(Collectors.toCollection(ArrayList::new));
        if ("VIEWS".equals(sort)) {
            result.sort(Comparator.comparingDouble(EventShortDto::rating).reversed());
        } else {
            result.sort(Comparator.comparing(EventShortDto::eventDate));
        }
        return Pagination.slice(result, from, size);
    }

    public EventSnapshot snapshot(long eventId) {
        EventEntity event = entities.event(eventId);
        return new EventSnapshot(event.getId(), event.getInitiatorId(), event.getState().name(),
                event.getParticipantLimit(), event.isRequestModeration());
    }

    private void applyUpdate(EventEntity event, EventUpdate update) {
        if (update.title() != null) {
            event.setTitle(update.title());
        }
        if (update.annotation() != null) {
            event.setAnnotation(update.annotation());
        }
        if (update.description() != null) {
            event.setDescription(update.description());
        }
        if (update.category() != null) {
            event.setCategory(entities.category(update.category()));
        }
        if (update.eventDate() != null) {
            validateEventDate(update.eventDate());
            event.setEventDate(update.eventDate());
        }
        if (update.location() != null) {
            event.setLat(update.location().lat());
            event.setLon(update.location().lon());
        }
        if (update.paid() != null) {
            event.setPaid(update.paid());
        }
        if (update.participantLimit() != null) {
            event.setParticipantLimit(update.participantLimit());
        }
        if (update.requestModeration() != null) {
            event.setRequestModeration(update.requestModeration());
        }
    }

    private void validateEventDate(LocalDateTime date) {
        if (date.isBefore(LocalDateTime.now().plusHours(2))) {
            throw ApiException.badRequest("Event date must be at least two hours in the future");
        }
    }

    private EventFullDto toFull(EventEntity event) {
        return toFull(List.of(event)).getFirst();
    }

    private List<EventFullDto> toFull(List<EventEntity> found) {
        Map<Long, Long> confirmed = confirmed(found);
        Map<Long, Double> ratings = statistics.ratings(found);
        return found.stream().map(event -> mapper.fullDto(event, confirmed.getOrDefault(event.getId(), 0L),
                ratings.getOrDefault(event.getId(), 0.0))).toList();
    }

    private List<EventShortDto> toShort(List<EventEntity> found) {
        return mapper.shortDtos(found, confirmed(found), statistics.ratings(found));
    }

    private Map<Long, Long> confirmed(List<EventEntity> found) {
        return confirmedRequests.counts(found.stream().map(EventEntity::getId).toList());
    }
}
