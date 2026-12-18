package ru.practicum.ewm.analyzer.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.analyzer.model.UserInteractionEntity;

public interface UserInteractionRepository extends JpaRepository<UserInteractionEntity, Long> {
    List<UserInteractionEntity> findByUserIdOrderByActedAtDesc(long userId);

    Optional<UserInteractionEntity> findByUserIdAndEventId(long userId, long eventId);

    @Query("select i.eventId from UserInteractionEntity i where i.userId = :userId")
    List<Long> findEventIdsByUserId(@Param("userId") long userId);

    @Query("select i.eventId, sum(i.weight) from UserInteractionEntity i where i.eventId in :eventIds "
            + "group by i.eventId")
    List<Object[]> sumWeights(@Param("eventIds") Collection<Long> eventIds);
}
