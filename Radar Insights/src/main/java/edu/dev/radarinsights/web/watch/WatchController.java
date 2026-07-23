package edu.dev.radarinsights.web.watch;

import edu.dev.radarinsights.domain.Watch;
import edu.dev.radarinsights.repository.WatchRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/watches")
public class WatchController {

    private final WatchRepository watchRepository;

    public WatchController(WatchRepository watchRepository) {
        this.watchRepository = watchRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WatchResponse create(@Valid @RequestBody WatchRequest request) {
        Watch watch = Watch.builder()
                .type(request.type())
                .name(request.name())
                .config(request.config())
                .active(true)
                .build();
        return WatchResponse.from(watchRepository.save(watch));
    }

    @GetMapping
    public List<WatchResponse> list() {
        return watchRepository.findAll().stream()
                .map(WatchResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public WatchResponse get(@PathVariable UUID id) {
        return watchRepository.findById(id)
                .map(WatchResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Watch no encontrado: " + id));
    }
}
