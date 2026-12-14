package ru.practicum.ewm.main.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.main.model.ParticipationRequestEntity;
import ru.practicum.ewm.main.model.RequestStatus;

public interface ParticipationRequestRepository extends JpaRepository<ParticipationRequestEntity, Long> {
    List<ParticipationRequestEntity> findByRequester_IdOrderByCreatedAsc(Long requesterId);

    List<ParticipationRequestEntity> findByEvent_IdOrderByCreatedAsc(Long eventId);

    long countByEvent_IdAndStatus(Long eventId, RequestStatus status);

    @Query("select r.event.id, count(r) from ParticipationRequestEntity r "
            + "where r.event.id in :eventIds and r.status = :status group by r.event.id")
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

    boolean existsByEvent_IdAndRequester_Id(Long eventId, Long requesterId);
}
