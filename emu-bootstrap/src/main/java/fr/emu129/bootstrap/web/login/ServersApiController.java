package fr.emu129.bootstrap.web.login;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.bootstrap.config.AnnouncedServers;

/**
 * Les serveurs de jeu, dans l'ordre où l'écran de connexion les propose. Public : le site s'en sert pour nommer
 * celui dont il montre les pages ({@code /api/servers/{id}/…}).
 */
@RestController
@RequestMapping("/api/servers")
class ServersApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic();

    private final List<ServerView> servers;

    ServersApiController(AnnouncedServers announced) {
        this.servers = announced.servers().stream().map(server -> new ServerView(server.id(), server.name(),
                server.description(), server.type().name().toLowerCase(Locale.ROOT))).toList();
    }

    /** @param type classic ou temporis */
    record ServerView(int id, String name, String description, String type) {
    }

    @GetMapping
    ResponseEntity<List<ServerView>> servers() {
        return ResponseEntity.ok().cacheControl(CACHE).body(servers);
    }
}
