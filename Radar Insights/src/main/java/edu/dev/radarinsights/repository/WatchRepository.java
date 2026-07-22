package edu.dev.radarinsights.repository;

import edu.dev.radarinsights.domain.Watch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WatchRepository extends JpaRepository<Watch, UUID> {
}
