package ru.practicum.ewm.event.dto;

import java.util.List;

public record CompilationDto(List<EventShortDto> events, Long id, Boolean pinned, String title) {
}
