package ru.practicum.ewm.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CompilationRequest(List<Long> events, Boolean pinned, @NotBlank @Size(max = 50) String title) {
}
