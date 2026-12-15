package ru.practicum.ewm.main.dto;

import java.util.List;

public record RequestStatusResult(List<RequestDto> confirmedRequests, List<RequestDto> rejectedRequests) {
}
