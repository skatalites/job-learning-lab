package edu.dev.radarinsights.web.watch;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record WatchRequest(
        @NotBlank String type,
        @NotBlank String name,
        @NotNull Map<String, Object> config
) {
}
