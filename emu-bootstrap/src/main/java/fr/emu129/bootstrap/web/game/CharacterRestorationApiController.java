package fr.emu129.bootstrap.web.game;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.shop.CharacterRestorationUseCase;
import fr.emu129.application.port.in.shop.CharacterRestorationUseCase.Restorable;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.character.CharacterId;

/** Le retour des personnages supprimés du compte connecté, sur ce serveur. */
@RestController
@RequestMapping("/api/account/characters/deleted")
class CharacterRestorationApiController {

    private final CharacterRestorationUseCase restoration;
    private final AccountGuard guard;

    CharacterRestorationApiController(CharacterRestorationUseCase restoration, AccountGuard guard) {
        this.restoration = restoration;
        this.guard = guard;
    }

    /** @param until le dernier instant où il peut revenir */
    record DeletedRow(long id, String name, int breed, int level, Instant until, boolean nameTaken) {

        static DeletedRow of(Restorable restorable) {
            return new DeletedRow(restorable.character().id().value(), restorable.character().name().value(),
                    restorable.character().breed().id(), restorable.character().level().value(), restorable.until(),
                    restorable.nameTaken());
        }
    }

    record OfferRow(long price, List<DeletedRow> characters) {
    }

    /** @param newName absent ou vide s'il revient avec son nom */
    record Order(long id, String newName) {
    }

    @GetMapping
    ResponseEntity<Object> offer(HttpServletRequest request) {
        return guard.signedIn(request, account -> restoration.offerTo(account.id())
                .map(offer -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body((Object) new OfferRow(
                        offer.price(), offer.characters().stream().map(DeletedRow::of).toList())))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale")));
    }

    @PostMapping
    ResponseEntity<Object> restore(@RequestBody Order order, HttpServletRequest request) {
        return guard.signedIn(request, account -> order.id() <= 0
                ? ApiErrors.error(HttpStatus.NOT_FOUND, "character_not_found")
                : ShopReceipts.answer(restoration.restore(account.id(), new CharacterId(order.id()),
                        Optional.ofNullable(order.newName()).filter(name -> !name.isBlank()))));
    }
}
