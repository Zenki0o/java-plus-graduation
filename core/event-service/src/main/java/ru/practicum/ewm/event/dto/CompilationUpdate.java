package ru.practicum.ewm.event.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record CompilationUpdate(List<Long> events, Boolean pinned, @Size(max = 50) String title) {
}
