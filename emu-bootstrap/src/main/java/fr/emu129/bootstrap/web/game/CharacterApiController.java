package fr.emu129.bootstrap.web.game;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.community.CharacterProfileUseCase;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;
import jakarta.servlet.http.HttpServletRequest;

/** La page publique d'un personnage (/characters/), et le réglage du joueur qui la masque. */
@RestController
class CharacterApiController {

    private final CharacterProfileUseCase profiles;
    private final AccountGuard guard;

    CharacterApiController(CharacterProfileUseCase profiles, AccountGuard guard) {
        this.profiles = profiles;
        this.guard = guard;
    }

    record Visibility(boolean hidden) {
    }

    /** Sans cache : une page masquée disparaît aussitôt. */
    @GetMapping("/api/characters/{name}")
    ResponseEntity<Object> profile(@PathVariable String name) {
        return profiles.profile(name)
                .<ResponseEntity<Object>>map(profile -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                        .body(profile))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_found"));
    }

    @GetMapping("/api/account/characters")
    ResponseEntity<Object> own(HttpServletRequest request) {
        return guard.signedIn(request, account -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(profiles.own(account.id())));
    }

    @PutMapping("/api/account/characters/{name}")
    ResponseEntity<Object> hide(@PathVariable String name, @RequestBody Visibility visibility,
                                HttpServletRequest request) {
        return guard.signedIn(request, account -> profiles.hide(account.id(), name, visibility.hidden())
                ? ResponseEntity.noContent().build() : ApiErrors.error(HttpStatus.NOT_FOUND, "character_not_found"));
    }
}
