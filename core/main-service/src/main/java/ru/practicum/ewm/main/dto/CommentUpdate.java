package ru.practicum.ewm.main.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentUpdate(@NotBlank @Size(min = 1, max = 2000) String text) {
}
