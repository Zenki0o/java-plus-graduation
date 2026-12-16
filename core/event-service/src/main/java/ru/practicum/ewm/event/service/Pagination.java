package ru.practicum.ewm.event.service;

import java.util.List;
import lombok.experimental.UtilityClass;

@UtilityClass
class Pagination {

    static <T> List<T> slice(List<T> list, int from, int size) {
        if (from >= list.size()) {
            return List.of();
        }
        return list.subList(from, from + Math.min(size, list.size() - from));
    }
}
