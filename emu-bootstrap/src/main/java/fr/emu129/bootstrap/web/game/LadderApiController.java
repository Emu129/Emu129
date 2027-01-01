package fr.emu129.bootstrap.web.game;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.community.BrowseLadderUseCase;

/** Les classements du site (/ladder/), en lecture seule et sans connexion. */
@RestController
@RequestMapping("/api/ladder")
class LadderApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(2)).cachePublic();

    private final BrowseLadderUseCase ladder;

    LadderApiController(BrowseLadderUseCase ladder) {
        this.ladder = ladder;
    }

    @GetMapping("/characters")
    ResponseEntity<Object> characters(@RequestParam(defaultValue = "0") int breed,
                                      @RequestParam(defaultValue = "false") boolean bots,
                                      @RequestParam(defaultValue = "1") int page) {
        return ok(ladder.characters(breed, bots, page));
    }

    @GetMapping("/guilds")
    ResponseEntity<Object> guilds(@RequestParam(defaultValue = "1") int page) {
        return ok(ladder.guilds(page));
    }

    @GetMapping("/jobs")
    ResponseEntity<Object> jobs(@RequestParam(defaultValue = "false") boolean bots) {
        return ok(ladder.jobs(bots));
    }

    @GetMapping("/jobs/{id:\\d{1,9}}")
    ResponseEntity<Object> job(@PathVariable int id, @RequestParam(defaultValue = "false") boolean bots,
                               @RequestParam(defaultValue = "1") int page) {
        return ok(ladder.job(id, bots, page));
    }

    @GetMapping("/achievements")
    ResponseEntity<Object> achievements(@RequestParam(defaultValue = "1") int page) {
        return ok(ladder.achievements(page));
    }

    private static ResponseEntity<Object> ok(Object body) {
        return ResponseEntity.ok().cacheControl(CACHE).body(body);
    }
}
