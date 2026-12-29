package fr.emu129.bootstrap.web.game;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.community.GuildSheetUseCase;
import fr.emu129.bootstrap.web.ApiErrors;

/** La page publique d'une guilde (/guilds/), en lecture seule et sans connexion. */
@RestController
class GuildApiController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic();

    private final GuildSheetUseCase guilds;

    GuildApiController(GuildSheetUseCase guilds) {
        this.guilds = guilds;
    }

    @GetMapping("/api/guilds/{id:\\d{1,18}}")
    ResponseEntity<Object> guild(@PathVariable long id) {
        return guilds.guild(id)
                .<ResponseEntity<Object>>map(guild -> ResponseEntity.ok().cacheControl(CACHE).body(guild))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_found"));
    }
}
