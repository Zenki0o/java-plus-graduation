package ru.practicum.ewm.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RequestStatusUpdate(@NotNull List<Long> requestIds, @NotBlank String status) {
}
