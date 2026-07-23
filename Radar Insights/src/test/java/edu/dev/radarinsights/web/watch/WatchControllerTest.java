package edu.dev.radarinsights.web.watch;

import edu.dev.radarinsights.domain.Watch;
import edu.dev.radarinsights.repository.WatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WatchController.class)
class WatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WatchRepository watchRepository;

    @Test
    void createsWatchAndReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        when(watchRepository.save(any(Watch.class))).thenAnswer(invocation -> {
            Watch watch = invocation.getArgument(0);
            watch.setId(id);
            watch.setCreatedAt(Instant.parse("2026-07-22T00:00:00Z"));
            return watch;
        });

        WatchRequest request = new WatchRequest("github_trends", "Python trends", Map.of("language", "python", "min_stars", 100));

        mockMvc.perform(post("/api/watches")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.type").value("github_trends"))
                .andExpect(jsonPath("$.name").value("Python trends"))
                .andExpect(jsonPath("$.active").value(true));

        verify(watchRepository).save(any(Watch.class));
    }

    @Test
    void rejectsBlankName() throws Exception {
        WatchRequest request = new WatchRequest("github_trends", "", Map.of("language", "python"));

        mockMvc.perform(post("/api/watches")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsWatches() throws Exception {
        Watch watch = Watch.builder()
                .id(UUID.randomUUID())
                .type("github_trends")
                .name("Python trends")
                .config(Map.of("language", "python"))
                .active(true)
                .createdAt(Instant.parse("2026-07-22T00:00:00Z"))
                .build();
        when(watchRepository.findAll()).thenReturn(List.of(watch));

        mockMvc.perform(get("/api/watches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Python trends"));
    }

    @Test
    void returns404WhenWatchMissing() throws Exception {
        UUID id = UUID.randomUUID();
        when(watchRepository.findById(id)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/watches/" + id))
                .andExpect(status().isNotFound());
    }
}
