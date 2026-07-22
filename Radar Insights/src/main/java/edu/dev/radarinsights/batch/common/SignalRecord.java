package edu.dev.radarinsights.batch.common;

import java.time.Instant;
import java.util.Map;

/**
 * Representa un Signal leído desde DynamoDB. No es entidad JPA — Signal vive
 * solo en DynamoDB (ver docs/ARCHITECTURE.md, tabla {@code signals}).
 */
public record SignalRecord(String watchId, String source, Instant capturedAt, Map<String, Object> payload) {
}
