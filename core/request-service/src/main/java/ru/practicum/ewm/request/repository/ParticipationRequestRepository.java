package ru.practicum.ewm.request.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.request.model.ParticipationRequestEntity;
import ru.practicum.ewm.request.model.RequestStatus;

public interface ParticipationRequestRepository extends JpaRepository<ParticipationRequestEntity, Long> {
    List<ParticipationRequestEntity> findByRequesterIdOrderByCreatedAsc(Long requesterId);

    List<ParticipationRequestEntity> findByEventIdOrderByCreatedAsc(Long eventId);

    long countByEventIdAndStatus(Long eventId, RequestStatus status);

    boolean existsByEventIdAndRequesterId(Long eventId, Long requesterId);

    boolean existsByEventIdAndRequesterIdAndStatus(Long eventId, Long requesterId, RequestStatus status);

    @Query("select r.eventId, count(r) from ParticipationRequestEntity r "
            + "where r.eventId in :eventIds and r.status = :status group by r.eventId")
    List<Object[]> countGroupedByEventIds(@Param("eventIds") Collection<Long> eventIds,
            @Param("status") RequestStatus status);

    default Map<Long, Long> confirmedCounts(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : countGroupedByEventIds(eventIds, RequestStatus.CONFIRMED)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }
}
