package ru.practicum.ewm.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.user.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserServiceApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void clearUsers() {
        users.deleteAll();
    }

    @Test
    void shouldCreateGetAndDeleteUser() throws Exception {
        String body = mapper.writeValueAsString(Map.of("name", "Ivan", "email", "ivan@example.com"));
        String created = mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Ivan")).andReturn().getResponse()
                .getContentAsString();
        long id = mapper.readTree(created).path("id").asLong();

        mockMvc.perform(get("/admin/users").param("ids", String.valueOf(id))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("ivan@example.com"));
        mockMvc.perform(get("/internal/users/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ivan"));

        mockMvc.perform(delete("/admin/users/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/internal/users/" + id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("NOT_FOUND"));
    }

    @Test
    void shouldRejectDuplicateEmailAndInvalidPage() throws Exception {
        String body = mapper.writeValueAsString(Map.of("name", "Ivan", "email", "ivan@example.com"));
        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/admin/users").param("from", "-1").param("size", "10")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("BAD_REQUEST"));
        assertThat(mockMvc).isNotNull();
    }
}
