package ru.practicum.ewm.request.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.request.client.EventClient;
import ru.practicum.ewm.request.client.UserClient;
import ru.practicum.ewm.request.dto.EventSnapshot;
import ru.practicum.ewm.request.dto.UserShortDto;
import ru.practicum.ewm.request.repository.ParticipationRequestRepository;
import ru.practicum.stats.client.UserActionClient;
import ru.practicum.stats.client.UserActionType;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RequestServiceApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private ParticipationRequestRepository requests;

    @MockBean
    private EventClient events;

    @MockBean
    private UserClient users;

    @MockBean
    private UserActionClient actions;

    @BeforeEach
    void clearData() {
        requests.deleteAll();
        when(users.getUser(anyLong())).thenAnswer(invocation -> new UserShortDto(invocation.getArgument(0), "user"));
        when(events.getEvent(anyLong())).thenReturn(new EventSnapshot(4L, 7L, "PUBLISHED", 1, true));
    }

    @Test
    void shouldConfirmAndCancelRequest() throws Exception {
        String created = mockMvc.perform(post("/users/8/requests").param("eventId", "4")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING")).andReturn().getResponse().getContentAsString();
        long requestId = mapper.readTree(created).path("id").asLong();
        mockMvc.perform(get("/users/8/requests")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        mockMvc.perform(patch("/users/7/events/4/requests").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("requestIds", List.of(requestId), "status", "CONFIRMED"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.confirmedRequests[0].status").value("CONFIRMED"));
        verify(actions).collect(8L, 4L, UserActionType.REGISTER);
        mockMvc.perform(get("/internal/requests/confirmed").param("userId", "8").param("eventId", "4"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").value(true));
        mockMvc.perform(post("/internal/requests/confirmed-counts").contentType(MediaType.APPLICATION_JSON)
                .content("[4]")).andExpect(status().isOk()).andExpect(jsonPath("$[0].count").value(1));
        mockMvc.perform(patch("/users/8/requests/" + requestId + "/cancel")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));
        mockMvc.perform(post("/internal/requests/confirmed-counts").contentType(MediaType.APPLICATION_JSON)
                .content("[4]")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        assertThat(requests.count()).isEqualTo(1);
    }

    @Test
    void shouldRejectRequestForUnpublishedEvent() throws Exception {
        when(events.getEvent(4L)).thenReturn(new EventSnapshot(4L, 7L, "PENDING", 0, true));
        mockMvc.perform(post("/users/8/requests").param("eventId", "4")).andExpect(status().isConflict());
    }
}
