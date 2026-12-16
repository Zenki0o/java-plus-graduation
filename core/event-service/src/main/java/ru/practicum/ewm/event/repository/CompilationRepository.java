package ru.practicum.ewm.event.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.ewm.event.model.CompilationEntity;

public interface CompilationRepository extends JpaRepository<CompilationEntity, Long> {
    List<CompilationEntity> findByPinned(boolean pinned);
}
