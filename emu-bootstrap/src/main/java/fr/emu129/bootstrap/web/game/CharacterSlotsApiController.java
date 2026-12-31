package fr.emu129.bootstrap.web.game;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.shop.CharacterSlotsUseCase;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;

/** Les emplacements de personnage en plus, vendus sur ce serveur au compte connecté. */
@RestController
@RequestMapping("/api/account/characters/slots")
class CharacterSlotsApiController {

    private final CharacterSlotsUseCase slots;
    private final AccountGuard guard;

    CharacterSlotsApiController(CharacterSlotsUseCase slots, AccountGuard guard) {
        this.slots = slots;
        this.guard = guard;
    }

    @GetMapping
    ResponseEntity<Object> offer(HttpServletRequest request) {
        return guard.signedIn(request, account -> slots.offerTo(account.id())
                .map(offer -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body((Object) offer))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale")));
    }

    @PostMapping
    ResponseEntity<Object> buy(HttpServletRequest request) {
        return guard.signedIn(request, account -> ShopReceipts.answer(slots.buy(account.id())));
    }
}
