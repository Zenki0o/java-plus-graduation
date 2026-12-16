package ru.practicum.ewm.event.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.practicum.ewm.event.model.EventEntity;

public interface EventRepository extends JpaRepository<EventEntity, Long>, JpaSpecificationExecutor<EventEntity> {
    @Override
    @EntityGraph(attributePaths = "category")
    List<EventEntity> findAll(Specification<EventEntity> spec);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<EventEntity> findAll(Specification<EventEntity> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "category")
    List<EventEntity> findAllById(Iterable<Long> ids);
}
