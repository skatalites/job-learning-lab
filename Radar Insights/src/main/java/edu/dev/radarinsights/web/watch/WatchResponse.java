package edu.dev.radarinsights.web.watch;

import edu.dev.radarinsights.domain.Watch;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WatchResponse(
        UUID id,
        String type,
        String name,
        Map<String, Object> config,
        boolean active,
        Instant createdAt
) {
    public static WatchResponse from(Watch watch) {
        return new WatchResponse(
                watch.getId(),
                watch.getType(),
                watch.getName(),
                watch.getConfig(),
                watch.isActive(),
                watch.getCreatedAt()
        );
    }
}
