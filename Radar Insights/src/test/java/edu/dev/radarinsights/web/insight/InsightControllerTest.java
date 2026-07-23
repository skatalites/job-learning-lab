package edu.dev.radarinsights.web.insight;

import edu.dev.radarinsights.domain.Insight;
import edu.dev.radarinsights.domain.Watch;
import edu.dev.radarinsights.repository.InsightRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InsightController.class)
class InsightControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InsightRepository insightRepository;

    @Test
    void listsInsightsForWatch() throws Exception {
        UUID watchId = UUID.randomUUID();
        Watch watch = Watch.builder().id(watchId).build();
        Insight insight = Insight.builder()
                .id(UUID.randomUUID())
                .watch(watch)
                .category("github_trends")
                .summary("Repo en tendencia: someone/repo (100 estrellas)")
                .data(Map.of("repo", "someone/repo", "stars", 100))
                .createdAt(Instant.parse("2026-07-22T00:00:00Z"))
                .build();
        when(insightRepository.findByWatchIdOrderByCreatedAtDesc(watchId)).thenReturn(List.of(insight));

        mockMvc.perform(get("/api/insights").param("watchId", watchId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].watchId").value(watchId.toString()))
                .andExpect(jsonPath("$[0].category").value("github_trends"))
                .andExpect(jsonPath("$[0].data.repo").value("someone/repo"));
    }

    @Test
    void requiresWatchIdParam() throws Exception {
        mockMvc.perform(get("/api/insights"))
                .andExpect(status().isBadRequest());
    }
}
