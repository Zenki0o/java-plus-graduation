package ru.practicum.stats.client;

public interface UserActionClient {
    void collect(long userId, long eventId, UserActionType type);
}
