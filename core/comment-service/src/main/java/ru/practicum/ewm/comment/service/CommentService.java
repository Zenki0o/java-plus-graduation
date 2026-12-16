package ru.practicum.ewm.comment.service;

import feign.FeignException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.comment.client.EventClient;
import ru.practicum.ewm.comment.client.RemoteCalls;
import ru.practicum.ewm.comment.client.UserClient;
import ru.practicum.ewm.comment.dto.CommentDto;
import ru.practicum.ewm.comment.dto.CommentModeration;
import ru.practicum.ewm.comment.dto.CommentRequest;
import ru.practicum.ewm.comment.dto.CommentUpdate;
import ru.practicum.ewm.comment.dto.EventSnapshot;
import ru.practicum.ewm.comment.dto.UserShortDto;
import ru.practicum.ewm.comment.exception.ApiException;
import ru.practicum.ewm.comment.exception.DependencyUnavailableException;
import ru.practicum.ewm.comment.model.CommentEntity;
import ru.practicum.ewm.comment.model.CommentStatus;
import ru.practicum.ewm.comment.repository.CommentRepository;
import ru.practicum.ewm.comment.repository.OffsetPageRequest;

@Service
@Transactional(readOnly = true)
public class CommentService {
    private static final Logger log = LoggerFactory.getLogger(CommentService.class);

    private final CommentRepository comments;

    private final EventClient events;

    private final UserClient users;

    public CommentService(CommentRepository comments, EventClient events, UserClient users) {
        this.comments = comments;
        this.events = events;
        this.users = users;
    }

    @Transactional
    public CommentDto createComment(long userId, CommentRequest request) {
        UserShortDto author = requireUser(userId);
        EventSnapshot event = requireEvent(request.eventId());
        if (!"PUBLISHED".equals(event.state())) {
            throw ApiException.conflict("Event is not published");
        }
        CommentEntity comment = new CommentEntity();
        comment.setText(request.text());
        comment.setCreated(LocalDateTime.now());
        comment.setAuthorId(author.id());
        comment.setAuthorName(author.name());
        comment.setEventId(event.id());
        comment.setStatus(CommentStatus.PENDING);
        return toDto(comments.save(comment));
    }

    public List<CommentDto> getUserComments(long userId, int from, int size) {
        ensureUser(userId);
        return comments.findAll((root, query, cb) -> cb.equal(root.get("authorId"), userId),
                new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent().stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public CommentDto updateComment(long userId, long commentId, CommentUpdate update) {
        CommentEntity comment = ownComment(userId, commentId);
        comment.setText(update.text());
        comment.setStatus(CommentStatus.PENDING);
        comment.setPublishedOn(null);
        return toDto(comment);
    }

    @Transactional
    public void deleteComment(long userId, long commentId) {
        comments.delete(ownComment(userId, commentId));
    }

    public List<CommentDto> getPublishedComments(long eventId, int from, int size) {
        Optional<EventSnapshot> event = readEvent(eventId);
        if (event.isPresent() && !"PUBLISHED".equals(event.get().state())) {
            throw ApiException.notFound("Published event was not found");
        }
        Specification<CommentEntity> spec = (root, query, cb) -> cb.and(cb.equal(root.get("eventId"), eventId),
                cb.equal(root.get("status"), CommentStatus.PUBLISHED));
        return comments.findAll(spec, new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent()
                .stream().map(this::toDto).toList();
    }

    public CommentDto getPublishedComment(long commentId) {
        CommentEntity comment = comment(commentId);
        Optional<EventSnapshot> event = readEvent(comment.getEventId());
        boolean eventHidden = event.isPresent() && !"PUBLISHED".equals(event.get().state());
        if (comment.getStatus() != CommentStatus.PUBLISHED || eventHidden) {
            throw ApiException.notFound("Published comment was not found");
        }
        return toDto(comment);
    }

    public List<CommentDto> searchComments(List<Long> users, List<Long> events, List<String> states,
            LocalDateTime rangeStart, LocalDateTime rangeEnd, int from, int size) {
        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
            throw ApiException.badRequest("rangeStart must not be after rangeEnd");
        }
        Specification<CommentEntity> spec = (root, query, cb) -> cb.conjunction();
        if (users != null && !users.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("authorId").in(users));
        }
        if (events != null && !events.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("eventId").in(events));
        }
        if (states != null && !states.isEmpty()) {
            List<CommentStatus> parsed = states.stream().map(CommentStatus::from).toList();
            spec = spec.and((root, query, cb) -> root.get("status").in(parsed));
        }
        if (rangeStart != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("created"), rangeStart));
        }
        if (rangeEnd != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("created"), rangeEnd));
        }
        return comments.findAll(spec, new OffsetPageRequest(from, size, Sort.by("created").descending())).getContent()
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public CommentDto moderateComment(long commentId, CommentModeration moderation) {
        CommentEntity comment = comment(commentId);
        CommentStatus status = CommentStatus.from(moderation.status());
        if (status != CommentStatus.PUBLISHED && status != CommentStatus.REJECTED) {
            throw ApiException.badRequest("Status must be PUBLISHED or REJECTED");
        }
        if (comment.getStatus() == status) {
            throw ApiException.conflict("Comment already has status " + status.name());
        }
        comment.setStatus(status);
        comment.setPublishedOn(status == CommentStatus.PUBLISHED ? LocalDateTime.now() : null);
        return toDto(comment);
    }

    @Transactional
    public void deleteCommentByAdmin(long commentId) {
        comments.delete(comment(commentId));
    }

    private CommentEntity ownComment(long userId, long commentId) {
        ensureUser(userId);
        CommentEntity comment = comment(commentId);
        if (!comment.getAuthorId().equals(userId)) {
            throw ApiException.notFound("Comment does not belong to user");
        }
        return comment;
    }

    private CommentEntity comment(long id) {
        return comments.findById(id).orElseThrow(() -> ApiException.notFound("Comment with id=" + id + " was not found"));
    }

    private UserShortDto requireUser(long userId) {
        try {
            return users.getUser(userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private void ensureUser(long userId) {
        try {
            users.getUser(userId);
        } catch (DependencyUnavailableException exception) {
            log.warn("user-service is unavailable, comment operation continues for user id={}", userId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private EventSnapshot requireEvent(long eventId) {
        try {
            return events.getEvent(eventId);
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private Optional<EventSnapshot> readEvent(long eventId) {
        try {
            return Optional.of(events.getEvent(eventId));
        } catch (DependencyUnavailableException exception) {
            log.warn("event-service is unavailable, published comments are returned from the local store");
            return Optional.empty();
        } catch (FeignException exception) {
            throw RemoteCalls.translate(exception);
        }
    }

    private CommentDto toDto(CommentEntity entity) {
        return new CommentDto(entity.getId(), entity.getText(), entity.getEventId(),
                new UserShortDto(entity.getAuthorId(), entity.getAuthorName()), entity.getStatus().name(),
                entity.getCreated(), entity.getPublishedOn());
    }
}
