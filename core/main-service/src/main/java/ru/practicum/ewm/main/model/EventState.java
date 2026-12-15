package ru.practicum.ewm.main.model;

public enum EventState {
    PENDING,
    PUBLISHED,
    CANCELED;

    public static EventState from(String value) {
        try {
            return EventState.valueOf(value);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Unknown event state: " + value);
        }
    }
}
