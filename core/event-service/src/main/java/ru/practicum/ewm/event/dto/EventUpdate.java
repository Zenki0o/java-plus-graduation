package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import ru.practicum.ewm.event.model.StateAction;

public record EventUpdate(@Size(min = 3, max = 120) String title, @Size(min = 20, max = 2000) String annotation,
        @Size(min = 20, max = 7000) String description, Long category,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime eventDate, @Valid Location location,
        Boolean paid, @PositiveOrZero Integer participantLimit, Boolean requestModeration, StateAction stateAction) {
}
