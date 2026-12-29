package fr.emu129.bootstrap.web.game;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.community.CountPlayersUseCase;

/** L'état du serveur pour le site : s'il répond, il est en ligne ; le serveur de connexion dit 503 à sa place sinon. */
@RestController
class StatusApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofSeconds(20)).cachePublic();

    private final CountPlayersUseCase count;

    StatusApiController(CountPlayersUseCase count) {
        this.count = count;
    }

    record Status(int players) {
    }

    @GetMapping("/api/status")
    ResponseEntity<Status> status() {
        return ResponseEntity.ok().cacheControl(CACHE).body(new Status(count.players()));
    }
}
