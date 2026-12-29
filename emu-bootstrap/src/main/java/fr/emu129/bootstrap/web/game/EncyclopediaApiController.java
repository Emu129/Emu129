package fr.emu129.bootstrap.web.game;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase;

/**
 * L'encyclopédie du site (/encyclopedia/) : monstres, objets et panoplies du serveur, en lecture seule et sans
 * connexion. Le site relaie /api/ jusqu'ici. Les réponses changent rarement : le navigateur les garde un moment.
 */
@RestController
@RequestMapping("/api/encyclopedia")
class EncyclopediaApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(10)).cachePublic();
    private static final int MAX_QUERY_LENGTH = 100;

    private final BrowseEncyclopediaUseCase encyclopedia;

    EncyclopediaApiController(BrowseEncyclopediaUseCase encyclopedia) {
        this.encyclopedia = encyclopedia;
    }

    @GetMapping("/filters")
    ResponseEntity<Object> filters() {
        return ok(encyclopedia.filters());
    }

    @GetMapping("/monsters")
    ResponseEntity<Object> monsters(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "") String family,
                                    @RequestParam(defaultValue = "1") int page) {
        return ok(encyclopedia.monsters(query(q), query(family), page));
    }

    @GetMapping("/monsters/{id:\\d+}")
    ResponseEntity<Object> monster(@PathVariable int id) {
        return found(encyclopedia.monster(id));
    }

    @GetMapping("/items")
    ResponseEntity<Object> items(@RequestParam(defaultValue = "") String q,
                                 @RequestParam(required = false) Integer type,
                                 @RequestParam(defaultValue = "0") int minLevel,
                                 @RequestParam(defaultValue = "0") int maxLevel,
                                 @RequestParam(defaultValue = "1") int page) {
        return ok(encyclopedia.items(query(q), type, minLevel, maxLevel, page));
    }

    @GetMapping("/items/{id:\\d+}")
    ResponseEntity<Object> item(@PathVariable int id) {
        return found(encyclopedia.item(id));
    }

    @GetMapping("/sets")
    ResponseEntity<Object> sets(@RequestParam(defaultValue = "") String q,
                                @RequestParam(defaultValue = "1") int page) {
        return ok(encyclopedia.sets(query(q), page));
    }

    @GetMapping("/sets/{id:\\d+}")
    ResponseEntity<Object> set(@PathVariable int id) {
        return found(encyclopedia.set(id));
    }

    @GetMapping("/dungeons")
    ResponseEntity<Object> dungeons(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "1") int page) {
        return ok(encyclopedia.dungeons(query(q), page));
    }

    @GetMapping("/dungeons/{id:\\d+}")
    ResponseEntity<Object> dungeon(@PathVariable int id) {
        return found(encyclopedia.dungeon(id));
    }

    private static String query(String text) {
        String stripped = text.strip();
        return stripped.length() > MAX_QUERY_LENGTH ? stripped.substring(0, MAX_QUERY_LENGTH) : stripped;
    }

    private static ResponseEntity<Object> ok(Object body) {
        return ResponseEntity.ok().cacheControl(CACHE).body(body);
    }

    private static ResponseEntity<Object> found(Optional<?> sheet) {
        return sheet.<ResponseEntity<Object>>map(EncyclopediaApiController::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "not_found")));
    }
}
