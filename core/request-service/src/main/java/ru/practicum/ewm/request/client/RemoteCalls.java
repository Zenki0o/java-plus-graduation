package ru.practicum.ewm.request.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.experimental.UtilityClass;
import ru.practicum.ewm.request.exception.ApiException;

@UtilityClass
public class RemoteCalls {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static RuntimeException translate(FeignException exception) {
        String message = readMessage(exception);
        int status = exception.status();
        if (status == 404) {
            return ApiException.notFound(message);
        }
        if (status == 409) {
            return ApiException.conflict(message);
        }
        if (status == 400) {
            return ApiException.badRequest(message);
        }
        return exception;
    }

    private static String readMessage(FeignException exception) {
        try {
            String body = exception.contentUTF8();
            if (body != null && !body.isBlank()) {
                JsonNode node = MAPPER.readTree(body);
                if (node.hasNonNull("message")) {
                    return node.get("message").asText();
                }
            }
        } catch (Exception ignore) {
            return exception.getMessage();
        }
        return exception.getMessage() == null ? "Dependent service rejected the call" : exception.getMessage();
    }
}
