package ru.practicum.ewm.event.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.event.dto.CategoryDto;
import ru.practicum.ewm.event.dto.CompilationDto;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventRequest;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.Location;
import ru.practicum.ewm.event.dto.UserShortDto;
import ru.practicum.ewm.event.model.CategoryEntity;
import ru.practicum.ewm.event.model.CompilationEntity;
import ru.practicum.ewm.event.model.EventEntity;
import ru.practicum.ewm.event.model.EventState;

@Component
public class DtoMapper {
    public CategoryDto categoryDto(CategoryEntity entity) {
        return new CategoryDto(entity.getId(), entity.getName());
    }

    public UserShortDto shortUser(EventEntity entity) {
        return new UserShortDto(entity.getInitiatorId(), entity.getInitiatorName());
    }

    public EventEntity newEvent(EventRequest request, UserShortDto initiator, CategoryEntity category) {
        EventEntity event = new EventEntity();
        event.setTitle(request.title());
        event.setAnnotation(request.annotation());
        event.setDescription(request.description());
        event.setEventDate(request.eventDate());
        event.setCreatedOn(LocalDateTime.now());
        event.setPaid(Boolean.TRUE.equals(request.paid()));
        event.setParticipantLimit(request.participantLimit() == null ? 0 : request.participantLimit());
        event.setRequestModeration(!Boolean.FALSE.equals(request.requestModeration()));
        event.setLat(request.location().lat());
        event.setLon(request.location().lon());
        event.setInitiatorId(initiator.id());
        event.setInitiatorName(initiator.name());
        event.setCategory(category);
        event.setState(EventState.PENDING);
        return event;
    }

    public EventShortDto shortDto(EventEntity entity, long confirmedRequests, double rating) {
        return new EventShortDto(entity.getAnnotation(), categoryDto(entity.getCategory()), confirmedRequests,
                entity.getEventDate(), entity.getId(), shortUser(entity), entity.isPaid(), entity.getTitle(), rating);
    }

    public EventFullDto fullDto(EventEntity entity, long confirmedRequests, double rating) {
        return new EventFullDto(entity.getAnnotation(), categoryDto(entity.getCategory()), confirmedRequests,
                entity.getCreatedOn(), entity.getDescription(), entity.getEventDate(), entity.getId(),
                shortUser(entity), new Location(entity.getLat(), entity.getLon()), entity.getPublishedOn(),
                entity.isPaid(), entity.getParticipantLimit(), entity.isRequestModeration(), entity.getState().name(),
                entity.getTitle(), rating);
    }

    public List<EventShortDto> shortDtos(List<EventEntity> events, Map<Long, Long> confirmedRequests,
            Map<Long, Double> ratings) {
        return events.stream().map(event -> shortDto(event, confirmedRequests.getOrDefault(event.getId(), 0L),
                ratings.getOrDefault(event.getId(), 0.0))).toList();
    }

    public CompilationDto compilationDto(CompilationEntity entity, Map<Long, Long> confirmedRequests,
            Map<Long, Double> ratings) {
        return new CompilationDto(shortDtos(entity.getEvents(), confirmedRequests, ratings), entity.getId(),
                entity.isPinned(), entity.getTitle());
    }
}
