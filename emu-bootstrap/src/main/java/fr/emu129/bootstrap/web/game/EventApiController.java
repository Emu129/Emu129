package fr.emu129.bootstrap.web.game;

import java.time.Duration;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.event.BrowseEventsUseCase;
import fr.emu129.application.port.in.event.BrowseEventsUseCase.EventSheet;

/** Le calendrier des événements pour le site : un événement lancé ou coupé en jeu s'y voit dans la minute. */
@RestController
class EventApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic();

    private final BrowseEventsUseCase events;

    EventApiController(BrowseEventsUseCase events) {
        this.events = events;
    }

    @GetMapping("/api/events")
    ResponseEntity<List<EventSheet>> events() {
        return ResponseEntity.ok().cacheControl(CACHE).body(events.events());
    }
}
