package fr.emu129.bootstrap.web.game;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.shop.GuildRenamingUseCase;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;

/** Le changement de nom des guildes que mène le compte connecté sur ce serveur. */
@RestController
@RequestMapping("/api/account/characters/guilds")
class GuildRenamingApiController {

    private final GuildRenamingUseCase renaming;
    private final AccountGuard guard;

    GuildRenamingApiController(GuildRenamingUseCase renaming, AccountGuard guard) {
        this.renaming = renaming;
        this.guard = guard;
    }

    /** @param leader le personnage du compte qui mène la guilde */
    record Order(String leader, String newName) {
    }

    @GetMapping
    ResponseEntity<Object> offer(HttpServletRequest request) {
        return guard.signedIn(request, account -> renaming.offerTo(account.id())
                .map(offer -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body((Object) offer))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale")));
    }

    @PostMapping
    ResponseEntity<Object> rename(@RequestBody Order order, HttpServletRequest request) {
        return guard.signedIn(request, account ->
                ShopReceipts.answer(renaming.rename(account.id(), order.leader(), order.newName())));
    }
}
