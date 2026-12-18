package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record EventFullDto(String annotation, CategoryDto category, Long confirmedRequests,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createdOn, String description,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime eventDate, Long id, UserShortDto initiator,
        Location location, @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime publishedOn, Boolean paid,
        Integer participantLimit, Boolean requestModeration, String state, String title, double rating) {
}
