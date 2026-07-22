package edu.dev.radarinsights.repository;

import edu.dev.radarinsights.domain.Insight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InsightRepository extends JpaRepository<Insight, UUID> {
}
