package ru.practicum.ewm.event.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.ewm.event.model.CompilationEntity;

public interface CompilationRepository extends JpaRepository<CompilationEntity, Long> {
    @Override
    @EntityGraph(attributePaths = {"events", "events.category"})
    List<CompilationEntity> findAll();

    @Override
    @EntityGraph(attributePaths = {"events", "events.category"})
    Optional<CompilationEntity> findById(Long id);

    @EntityGraph(attributePaths = {"events", "events.category"})
    List<CompilationEntity> findByPinned(boolean pinned);
}
