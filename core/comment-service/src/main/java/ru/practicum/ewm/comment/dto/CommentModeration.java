package ru.practicum.ewm.comment.dto;

import jakarta.validation.constraints.NotBlank;

public record CommentModeration(@NotBlank String status) {
}
