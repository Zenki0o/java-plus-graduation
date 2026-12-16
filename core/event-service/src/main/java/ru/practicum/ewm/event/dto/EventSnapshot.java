package ru.practicum.ewm.event.dto;

public record EventSnapshot(Long id, Long initiatorId, String state, Integer participantLimit,
        Boolean requestModeration) {
}
