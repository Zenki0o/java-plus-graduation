package ru.practicum.ewm.comment.dto;

public record EventSnapshot(Long id, Long initiatorId, String state, Integer participantLimit,
        Boolean requestModeration) {
}
