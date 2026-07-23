package edu.dev.radarinsights.web.insight;

import edu.dev.radarinsights.domain.Insight;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record InsightResponse(
        UUID id,
        UUID watchId,
        String category,
        String summary,
        Map<String, Object> data,
        Instant createdAt
) {
    public static InsightResponse from(Insight insight) {
        return new InsightResponse(
                insight.getId(),
                insight.getWatch().getId(),
                insight.getCategory(),
                insight.getSummary(),
                insight.getData(),
                insight.getCreatedAt()
        );
    }
}
