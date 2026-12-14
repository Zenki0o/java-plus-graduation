package ru.practicum.stats.client;

public class StatsServerUnavailable extends StatsClientException {
    public StatsServerUnavailable(String message, Throwable cause) {
        super(message, null, cause);
    }
}
