package ru.practicum.ewm.aggregator;

import ru.practicum.ewm.stats.avro.ActionTypeAvro;

public final class ActionWeights {
    public static final double VIEW = 0.4;

    public static final double REGISTER = 0.8;

    public static final double LIKE = 1.0;

    private ActionWeights() {
    }

    public static double of(ActionTypeAvro type) {
        return switch (type) {
            case VIEW -> VIEW;
            case REGISTER -> REGISTER;
            case LIKE -> LIKE;
        };
    }
}
