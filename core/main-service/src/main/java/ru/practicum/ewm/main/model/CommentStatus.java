package ru.practicum.ewm.main.model;

public enum CommentStatus {
    PENDING,
    PUBLISHED,
    REJECTED;

    public static CommentStatus from(String value) {
        try {
            return CommentStatus.valueOf(value);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Unknown comment status: " + value);
        }
    }
}
