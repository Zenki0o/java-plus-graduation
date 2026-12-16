package ru.practicum.ewm.event.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.practicum.ewm.event.client.ConfirmedCount;
import ru.practicum.ewm.event.client.RequestCountClient;
import ru.practicum.ewm.event.client.UserClient;
import ru.practicum.ewm.event.dto.UserShortDto;
import ru.practicum.ewm.event.exception.DependencyUnavailableException;
import ru.practicum.ewm.event.repository.CategoryRepository;
import ru.practicum.ewm.event.repository.CompilationRepository;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.stats.client.StatsClient;
import ru.practicum.stats.dto.EndpointHit;
import ru.practicum.stats.dto.ViewStats;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(EventServiceApiTest.StatisticsConfiguration.class)
class EventServiceApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private CompilationRepository compilations;

    @Autowired
    private EventRepository events;

    @Autowired
    private TestStatsClient stats;

    @MockBean
    private UserClient users;

    @MockBean
    private RequestCountClient requests;

    @BeforeEach
    void clearData() {
        compilations.deleteAll();
        events.deleteAll();
        categories.deleteAll();
        stats.hits.clear();
        stats.readOnlyTransactions.clear();
        when(users.getUser(anyLong())).thenAnswer(invocation -> new UserShortDto(invocation.getArgument(0), "owner"));
        when(requests.confirmedCounts(any())).thenReturn(List.of());
    }

    @Test
    void shouldCreateAndGetCategory() throws Exception {
        mockMvc.perform(post("/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Концерты\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Концерты"));
        mockMvc.perform(get("/categories").param("from", "0").param("size", "10")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Концерты"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "/admin/events", "/categories", "/compilations", "/events", "/users/999/events" })
    void shouldRejectInvalidPaginationAtController(String path) throws Exception {
        mockMvc.perform(get(path).param("from", "-1").param("size", "10")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("BAD_REQUEST"));
        mockMvc.perform(get(path).param("from", "0").param("size", "0")).andExpect(status().isBadRequest());
    }

    @Test
    void shouldPersistCategoryUpdateAndRollbackConflictingName() throws Exception {
        long first = create("/admin/categories", Map.of("name", "First")).path("id").asLong();
        create("/admin/categories", Map.of("name", "Second"));
        mockMvc.perform(patch("/admin/categories/" + first).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("name", "Second")))).andExpect(status().isConflict());
        assertThat(read("/categories/" + first).path("name").asText()).isEqualTo("First");
        change("/admin/categories/" + first, Map.of("name", "Updated"));
        assertThat(read("/categories/" + first).path("name").asText()).isEqualTo("Updated");
    }

    @Test
    void shouldPublishEventAndReadConfirmedCountFromRequestService() throws Exception {
        long category = create("/admin/categories", Map.of("name", "Concerts")).path("id").asLong();
        long event = createEvent(7L, category);
        change("/users/7/events/" + event, Map.of("title", "Updated title"));
        assertThat(read("/users/7/events/" + event).path("title").asText()).isEqualTo("Updated title");
        change("/admin/events/" + event, Map.of("stateAction", "PUBLISH_EVENT"));
        when(requests.confirmedCounts(any())).thenReturn(List.of(new ConfirmedCount(event, 1L)));
        JsonNode published = read("/events/" + event);
        assertThat(published.path("state").asText()).isEqualTo("PUBLISHED");
        assertThat(published.path("confirmedRequests").asLong()).isEqualTo(1);
        assertThat(published.path("initiator").path("id").asLong()).isEqualTo(7);
        assertThat(stats.hits).anySatisfy(hit -> assertThat(hit.getUri()).isEqualTo("/events/" + event));
        mockMvc.perform(get("/internal/events/" + event)).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("PUBLISHED")).andExpect(jsonPath("$.initiatorId").value(7));
    }

    @Test
    void shouldKeepEventReadableWhenRequestServiceIsDown() throws Exception {
        long category = create("/admin/categories", Map.of("name", "Concerts")).path("id").asLong();
        long event = createEvent(7L, category);
        change("/admin/events/" + event, Map.of("stateAction", "PUBLISH_EVENT"));
        when(requests.confirmedCounts(any()))
                .thenThrow(new DependencyUnavailableException("request-service is unavailable", new RuntimeException()));
        assertThat(read("/events/" + event).path("confirmedRequests").asLong()).isZero();
    }

    @Test
    void shouldPersistCompilationFieldsAndEventMembershipWithoutExplicitSave() throws Exception {
        long category = create("/admin/categories", Map.of("name", "Concerts")).path("id").asLong();
        long event = createEvent(7L, category);
        long compilation = create("/admin/compilations", Map.of("title", "Original", "events", List.of(event)))
                .path("id").asLong();
        assertThat(read("/compilations/" + compilation).path("events").size()).isEqualTo(1);
        change("/admin/compilations/" + compilation, Map.of("title", "Changed", "pinned", true, "events", List.of()));
        JsonNode changed = read("/compilations/" + compilation);
        assertThat(changed.path("title").asText()).isEqualTo("Changed");
        assertThat(changed.path("pinned").asBoolean()).isTrue();
        assertThat(changed.path("events").size()).isZero();
    }

    @Test
    void shouldRollbackEventChangesWhenPublicationIsRejected() throws Exception {
        long category = create("/admin/categories", Map.of("name", "Concerts")).path("id").asLong();
        long event = createEvent(7L, category);
        change("/admin/events/" + event, Map.of("stateAction", "PUBLISH_EVENT"));
        mockMvc.perform(patch("/admin/events/" + event).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("title", "Invalid change", "stateAction", "REJECT_EVENT"))))
                .andExpect(status().isConflict());
        assertThat(read("/events/" + event).path("title").asText()).isEqualTo("Original title");
    }

    @Test
    void shouldUseReadOnlyTransactionsForEventReadsAndWriteTransactionsForCreation() throws Exception {
        long category = create("/admin/categories", Map.of("name", "Concerts")).path("id").asLong();
        long event = createEvent(7L, category);
        assertThat(stats.readOnlyTransactions).containsExactly(false);
        stats.readOnlyTransactions.clear();
        read("/users/7/events/" + event);
        read("/users/7/events");
        assertThat(stats.readOnlyTransactions).containsExactly(true, true);
    }

    @Test
    void fallbackReturnsEmptyConfirmedCountsAndRethrowsBusinessError() {
        RequestCountClient degraded = new ru.practicum.ewm.event.client.RequestCountFallback()
                .create(new RuntimeException("down"));
        assertThat(degraded.confirmedCounts(List.of(1L))).isEmpty();
        feign.Request request = feign.Request.create(feign.Request.HttpMethod.GET, "/internal/users/5", Map.of(), null,
                java.nio.charset.StandardCharsets.UTF_8, null);
        feign.FeignException notFound = new feign.FeignException.NotFound("missing", request,
                "{\"message\":\"User with id=5 was not found\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                Map.of());
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new ru.practicum.ewm.event.client.UserClientFallback()
                .create(notFound).getUser(5L)).isInstanceOf(feign.FeignException.NotFound.class);
    }

    private long createEvent(long owner, long category) throws Exception {
        return create("/users/" + owner + "/events", Map.of("title", "Original title", "annotation",
                "An annotation longer than twenty characters", "description",
                "A description longer than twenty characters", "category", category, "eventDate",
                LocalDateTime.now().plusDays(3).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), "location",
                Map.of("lat", 55.0, "lon", 37.0), "participantLimit", 1, "requestModeration", true)).path("id")
                .asLong();
    }

    private JsonNode create(String path, Object body) throws Exception {
        return mapper.readTree(mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                .content(body == null ? "" : mapper.writeValueAsString(body))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private JsonNode change(String path, Object body) throws Exception {
        return mapper.readTree(mockMvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON)
                .content(body == null ? "" : mapper.writeValueAsString(body))).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString());
    }

    private JsonNode read(String path) throws Exception {
        return mapper.readTree(mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString());
    }

    @TestConfiguration
    static class StatisticsConfiguration {
        @Bean
        @Primary
        TestStatsClient testStatsClient() {
            return new TestStatsClient();
        }
    }

    static class TestStatsClient extends StatsClient {
        private final List<EndpointHit> hits = new ArrayList<>();

        private final List<Boolean> readOnlyTransactions = new ArrayList<>();

        TestStatsClient() {
            super("http://localhost:9090");
        }

        @Override
        public void saveHit(EndpointHit hit) {
            hits.add(hit);
        }

        @Override
        public List<ViewStats> getStats(LocalDateTime start, LocalDateTime end, List<String> uris, boolean unique) {
            readOnlyTransactions.add(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            return List.of();
        }
    }
}
