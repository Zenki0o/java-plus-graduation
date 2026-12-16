package ru.practicum.ewm.request.dto;

public record EventSnapshot(Long id, Long initiatorId, String state, Integer participantLimit,
        Boolean requestModeration) {
}
