package ru.practicum.ewm.main.dto;

import jakarta.validation.constraints.NotBlank;

public record CommentModeration(@NotBlank String status) {
}
