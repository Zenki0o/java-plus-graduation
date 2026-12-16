package ru.practicum.ewm.comment.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record CommentDto(Long id, String text, Long event, UserShortDto author, String status,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime created,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime publishedOn) {
}
