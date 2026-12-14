package ru.practicum.ewm.main.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.main.dto.CategoryDto;
import ru.practicum.ewm.main.dto.CommentDto;
import ru.practicum.ewm.main.dto.CommentRequest;
import ru.practicum.ewm.main.dto.CompilationDto;
import ru.practicum.ewm.main.dto.EventFullDto;
import ru.practicum.ewm.main.dto.EventRequest;
import ru.practicum.ewm.main.dto.EventShortDto;
import ru.practicum.ewm.main.dto.Location;
import ru.practicum.ewm.main.dto.RequestDto;
import ru.practicum.ewm.main.dto.UserDto;
import ru.practicum.ewm.main.dto.UserShortDto;
import ru.practicum.ewm.main.model.CategoryEntity;
import ru.practicum.ewm.main.model.CommentEntity;
import ru.practicum.ewm.main.model.CommentStatus;
import ru.practicum.ewm.main.model.CompilationEntity;
import ru.practicum.ewm.main.model.EventEntity;
import ru.practicum.ewm.main.model.EventState;
import ru.practicum.ewm.main.model.ParticipationRequestEntity;
import ru.practicum.ewm.main.model.UserEntity;

@Component
public class DtoMapper {
    public UserDto userDto(UserEntity entity) {
        return new UserDto(entity.getId(), entity.getName(), entity.getEmail());
    }

    public UserShortDto shortUser(UserEntity entity) {
        return new UserShortDto(entity.getId(), entity.getName());
    }

    public CategoryDto categoryDto(CategoryEntity entity) {
        return new CategoryDto(entity.getId(), entity.getName());
    }

    public RequestDto requestDto(ParticipationRequestEntity entity) {
        return new RequestDto(entity.getCreated(), entity.getEvent().getId(), entity.getId(),
                entity.getRequester().getId(), entity.getStatus().name());
    }

    public EventEntity newEvent(EventRequest request, UserEntity initiator, CategoryEntity category) {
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
        event.setInitiator(initiator);
        event.setCategory(category);
        event.setState(EventState.PENDING);
        return event;
    }

    public EventShortDto shortDto(EventEntity entity, long confirmedRequests, long views) {
        return new EventShortDto(entity.getAnnotation(), categoryDto(entity.getCategory()), confirmedRequests,
                entity.getEventDate(), entity.getId(), shortUser(entity.getInitiator()), entity.isPaid(),
                entity.getTitle(), views);
    }

    public EventFullDto fullDto(EventEntity entity, long confirmedRequests, long views) {
        return new EventFullDto(entity.getAnnotation(), categoryDto(entity.getCategory()), confirmedRequests,
                entity.getCreatedOn(), entity.getDescription(), entity.getEventDate(), entity.getId(),
                shortUser(entity.getInitiator()), new Location(entity.getLat(), entity.getLon()),
                entity.getPublishedOn(), entity.isPaid(), entity.getParticipantLimit(), entity.isRequestModeration(),
                entity.getState().name(), entity.getTitle(), views);
    }

    public List<EventShortDto> shortDtos(List<EventEntity> events, Map<Long, Long> confirmedRequests,
            Map<Long, Long> views) {
        return events.stream()
                .map(event -> shortDto(event, confirmedRequests.getOrDefault(event.getId(), 0L),
                        views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    public CompilationDto compilationDto(CompilationEntity entity, Map<Long, Long> confirmedRequests,
            Map<Long, Long> views) {
        return new CompilationDto(shortDtos(entity.getEvents(), confirmedRequests, views), entity.getId(),
                entity.isPinned(), entity.getTitle());
    }

    public CommentEntity newComment(CommentRequest request, UserEntity author, EventEntity event) {
        CommentEntity comment = new CommentEntity();
        comment.setText(request.text());
        comment.setCreated(LocalDateTime.now());
        comment.setAuthor(author);
        comment.setEvent(event);
        comment.setStatus(CommentStatus.PENDING);
        return comment;
    }

    public CommentDto commentDto(CommentEntity entity) {
        return new CommentDto(entity.getId(), entity.getText(), entity.getEvent().getId(),
                shortUser(entity.getAuthor()), entity.getStatus().name(), entity.getCreated(),
                entity.getPublishedOn());
    }
}
