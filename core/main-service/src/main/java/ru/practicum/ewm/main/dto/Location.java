package ru.practicum.ewm.main.dto;

import jakarta.validation.constraints.NotNull;

public record Location(@NotNull Double lat, @NotNull Double lon) {
}
