package ru.practicum.ewm.analyzer.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.analyzer.model.EventSimilarityEntity;

public interface EventSimilarityRepository extends JpaRepository<EventSimilarityEntity, Long> {
    Optional<EventSimilarityEntity> findByEventAAndEventB(long eventA, long eventB);

    @Query("select s from EventSimilarityEntity s where s.eventA = :eventId or s.eventB = :eventId")
    List<EventSimilarityEntity> findByEvent(@Param("eventId") long eventId);

    @Query("select s from EventSimilarityEntity s where s.eventA in :eventIds or s.eventB in :eventIds")
    List<EventSimilarityEntity> findTouching(@Param("eventIds") Collection<Long> eventIds);
}
