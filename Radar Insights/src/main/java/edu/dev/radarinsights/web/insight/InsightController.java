package edu.dev.radarinsights.web.insight;

import edu.dev.radarinsights.repository.InsightRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/insights")
public class InsightController {

    private final InsightRepository insightRepository;

    public InsightController(InsightRepository insightRepository) {
        this.insightRepository = insightRepository;
    }

    @GetMapping
    public List<InsightResponse> list(@RequestParam UUID watchId) {
        return insightRepository.findByWatchIdOrderByCreatedAtDesc(watchId).stream()
                .map(InsightResponse::from)
                .toList();
    }
}
