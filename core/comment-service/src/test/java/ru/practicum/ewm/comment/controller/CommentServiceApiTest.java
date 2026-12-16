package ru.practicum.ewm.comment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.comment.client.EventClient;
import ru.practicum.ewm.comment.client.UserClient;
import ru.practicum.ewm.comment.dto.EventSnapshot;
import ru.practicum.ewm.comment.dto.UserShortDto;
import ru.practicum.ewm.comment.exception.DependencyUnavailableException;
import ru.practicum.ewm.comment.repository.CommentRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommentServiceApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private CommentRepository comments;

    @MockBean
    private EventClient events;

    @MockBean
    private UserClient users;

    @BeforeEach
    void clearData() {
        comments.deleteAll();
        when(users.getUser(anyLong())).thenAnswer(invocation -> new UserShortDto(invocation.getArgument(0), "author"));
        when(events.getEvent(anyLong())).thenReturn(new EventSnapshot(4L, 7L, "PUBLISHED", 0, true));
    }

    @ParameterizedTest
    @ValueSource(strings = { "/admin/comments", "/events/1/comments", "/users/999/comments" })
    void shouldRejectInvalidPagination(String path) throws Exception {
        mockMvc.perform(get(path).param("from", "-1").param("size", "10")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("BAD_REQUEST"));
    }

    @Test
    void shouldPublishRejectAndHideEventComments() throws Exception {
        when(events.getEvent(4L)).thenReturn(new EventSnapshot(4L, 7L, "PENDING", 0, true));
        mockMvc.perform(post("/users/8/comments").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("text", "Too early", "eventId", 4))))
                .andExpect(status().isConflict());

        when(events.getEvent(4L)).thenReturn(new EventSnapshot(4L, 7L, "PUBLISHED", 0, true));
        mockMvc.perform(post("/users/8/comments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\" \",\"eventId\":4}")).andExpect(status().isBadRequest());

        long comment = create("/users/8/comments", Map.of("text", "Great event, looking forward to it", "eventId", 4))
                .path("id").asLong();
        assertThat(read("/users/8/comments").get(0).path("status").asText()).isEqualTo("PENDING");
        mockMvc.perform(get("/comments/" + comment)).andExpect(status().isNotFound());
        assertThat(read("/events/4/comments").size()).isZero();

        JsonNode published = change("/admin/comments/" + comment, Map.of("status", "PUBLISHED"));
        assertThat(published.path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(published.path("publishedOn").isNull()).isFalse();
        assertThat(read("/comments/" + comment).path("author").path("id").asLong()).isEqualTo(8);
        assertThat(read("/events/4/comments").get(0).path("text").asText())
                .isEqualTo("Great event, looking forward to it");

        change("/users/8/comments/" + comment, Map.of("text", "Updated comment after publication for review"));
        mockMvc.perform(get("/comments/" + comment)).andExpect(status().isNotFound());
        change("/admin/comments/" + comment, Map.of("status", "REJECTED"));
        assertThat(read("/events/4/comments").size()).isZero();
        mockMvc.perform(patch("/users/9/comments/" + comment).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("text", "I should not edit this comment at all"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/admin/comments/" + comment).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"UNKNOWN\"}")).andExpect(status().isBadRequest());

        mockMvc.perform(delete("/users/8/comments/" + comment)).andExpect(status().isNoContent());
        long removedByAdmin = create("/users/8/comments",
                Map.of("text", "Another comment that admin will remove", "eventId", 4)).path("id").asLong();
        mockMvc.perform(delete("/admin/comments/" + removedByAdmin)).andExpect(status().isNoContent());
        mockMvc.perform(get("/admin/comments").param("events", "4").param("states", "PENDING")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(delete("/admin/comments/" + removedByAdmin)).andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnStoredCommentsWhenEventServiceIsDown() throws Exception {
        long comment = create("/users/8/comments", Map.of("text", "Great event, looking forward to it", "eventId", 4))
                .path("id").asLong();
        change("/admin/comments/" + comment, Map.of("status", "PUBLISHED"));
        when(events.getEvent(anyLong())).thenThrow(new DependencyUnavailableException("event-service is unavailable",
                new RuntimeException("down")));
        assertThat(read("/events/4/comments").get(0).path("id").asLong()).isEqualTo(comment);
    }

    private JsonNode create(String path, Object body) throws Exception {
        return mapper.readTree(mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body))).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString());
    }

    private JsonNode change(String path, Object body) throws Exception {
        return mapper.readTree(mockMvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body))).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString());
    }

    private JsonNode read(String path) throws Exception {
        return mapper.readTree(mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString());
    }
}
