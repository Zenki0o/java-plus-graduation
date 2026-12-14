package ru.practicum.ewm.main.service;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.dto.CompilationDto;
import ru.practicum.ewm.main.dto.CompilationRequest;
import ru.practicum.ewm.main.dto.CompilationUpdate;
import ru.practicum.ewm.main.model.CompilationEntity;
import ru.practicum.ewm.main.model.EventEntity;
import ru.practicum.ewm.main.repository.CompilationRepository;
import ru.practicum.ewm.main.repository.ParticipationRequestRepository;
import ru.practicum.ewm.main.mapper.DtoMapper;

@Service
@Transactional(readOnly = true)
public class CompilationService {
    private final CompilationRepository compilations;
    private final ParticipationRequestRepository requests;
    private final EntityResolver entities;
    private final DtoMapper mapper;
    private final EventStatisticsService statistics;

    public CompilationService(CompilationRepository compilations, ParticipationRequestRepository requests,
            EntityResolver entities, DtoMapper mapper, EventStatisticsService statistics) {
        this.compilations = compilations;
        this.requests = requests;
        this.entities = entities;
        this.mapper = mapper;
        this.statistics = statistics;
    }

    @Transactional
    public CompilationDto createCompilation(CompilationRequest request) {
        CompilationEntity entity = new CompilationEntity();
        entity.setTitle(request.title());
        entity.setPinned(Boolean.TRUE.equals(request.pinned()));
        entity.setEvents(entities.resolveEvents(request.events()));
        return toDto(compilations.save(entity));
    }

    @Transactional
    public CompilationDto updateCompilation(long id, CompilationUpdate update) {
        CompilationEntity entity = entities.compilation(id);
        if (update.title() != null)
            entity.setTitle(update.title());
        if (update.pinned() != null)
            entity.setPinned(update.pinned());
        if (update.events() != null)
            entity.setEvents(entities.resolveEvents(update.events()));
        return toDto(entity);
    }

    @Transactional
    public void deleteCompilation(long id) {
        compilations.delete(entities.compilation(id));
    }

    public List<CompilationDto> getCompilations(Boolean pinned, int from, int size) {
        List<CompilationEntity> all = pinned == null ? compilations.findAll() : compilations.findByPinned(pinned);
        return toDtos(Pagination.slice(all, from, size));
    }

    public CompilationDto getCompilation(long id) {
        return toDto(entities.compilation(id));
    }

    private CompilationDto toDto(CompilationEntity compilation) {
        return toDtos(List.of(compilation)).getFirst();
    }

    private List<CompilationDto> toDtos(List<CompilationEntity> compilations) {
        List<EventEntity> events = compilations.stream().flatMap(compilation -> compilation.getEvents().stream())
                .toList();
        Map<Long, Long> confirmed = requests.confirmedCounts(events.stream().map(EventEntity::getId).toList());
        Map<Long, Long> views = statistics.views(events);
        return compilations.stream().map(compilation -> mapper.compilationDto(compilation, confirmed, views)).toList();
    }
}
