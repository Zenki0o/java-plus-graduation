package ru.practicum.ewm.event.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.event.exception.ApiException;
import ru.practicum.ewm.event.model.CategoryEntity;
import ru.practicum.ewm.event.model.CompilationEntity;
import ru.practicum.ewm.event.model.EventEntity;
import ru.practicum.ewm.event.repository.CategoryRepository;
import ru.practicum.ewm.event.repository.CompilationRepository;
import ru.practicum.ewm.event.repository.EventRepository;

@Component
@Transactional(readOnly = true)
public class EntityResolver {
    private final CategoryRepository categories;

    private final EventRepository events;

    private final CompilationRepository compilations;

    public EntityResolver(CategoryRepository categories, EventRepository events, CompilationRepository compilations) {
        this.categories = categories;
        this.events = events;
        this.compilations = compilations;
    }

    public EventEntity ownedEvent(long userId, long eventId) {
        EventEntity event = event(eventId);
        if (!event.getInitiatorId().equals(userId)) {
            throw ApiException.notFound("Event was not found for user");
        }
        return event;
    }

    public CategoryEntity category(long id) {
        return categories.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category with id=" + id + " was not found"));
    }

    public EventEntity event(long id) {
        return events.findById(id).orElseThrow(() -> ApiException.notFound("Event with id=" + id + " was not found"));
    }

    public CompilationEntity compilation(long id) {
        return compilations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Compilation with id=" + id + " was not found"));
    }

    public List<EventEntity> resolveEvents(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<EventEntity> result = events.findAllById(ids);
        if (result.size() != ids.stream().distinct().count()) {
            throw ApiException.notFound("One or more events were not found");
        }
        return result;
    }
}
