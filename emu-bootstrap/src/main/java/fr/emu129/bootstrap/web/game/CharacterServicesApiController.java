package fr.emu129.bootstrap.web.game;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.shop.CharacterService;
import fr.emu129.application.port.in.shop.CharacterServicesUseCase;
import fr.emu129.application.port.in.shop.CharacterServicesUseCase.Order;
import fr.emu129.application.port.in.shop.ServiceReceipt;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.PlayerCharacter;

import jakarta.servlet.http.HttpServletRequest;

/** Les services de la boutique sur les personnages du compte connecté, un serveur de jeu à la fois. */
@RestController
class CharacterServicesApiController {

    private static final int COLOR_COUNT = 3;

    private final CharacterServicesUseCase services;
    private final AccountGuard guard;

    CharacterServicesApiController(CharacterServicesUseCase services, AccountGuard guard) {
        this.services = services;
        this.guard = guard;
    }

    /** @param colors ses trois couleurs, -1 pour celle de sa classe */
    record CharacterRow(String name, int breed, int gender, List<Integer> colors) {

        static CharacterRow of(PlayerCharacter character) {
            Colors colors = character.colors();
            return new CharacterRow(character.name().value(), character.breed().id(), character.gender().id(),
                    Stream.of(colors.primary(), colors.secondary(), colors.tertiary())
                            .map(color -> color.rgb().orElse(-1)).toList());
        }
    }

    /** @param prices prix en ogrines de chaque service en vente */
    record Counter(Map<String, Long> prices, List<CharacterRow> characters) {
    }

    /**
     * @param colors trois couleurs, -1 pour celle de la classe
     * @param breed  numéro de la nouvelle classe
     */
    record Purchase(String newName, List<Integer> colors, Integer breed) {
    }

    record Receipt(String name, long balance) {
    }

    @GetMapping("/api/account/characters/services")
    ResponseEntity<Object> counter(HttpServletRequest request) {
        return guard.signedIn(request, account -> {
            Map<String, Long> prices = new LinkedHashMap<>();
            services.prices().forEach((service, price) -> prices.put(service.id(), price));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Counter(prices,
                    services.charactersOf(account.id()).stream().map(CharacterRow::of).toList()));
        });
    }

    @PostMapping("/api/account/characters/{name}/services/{service}")
    ResponseEntity<Object> buy(@PathVariable String name, @PathVariable String service,
                               @RequestBody Purchase purchase, HttpServletRequest request) {
        return guard.signedIn(request, account -> CharacterService.of(service)
                .map(wanted -> buy(account.id(), wanted, name, purchase))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale")));
    }

    private ResponseEntity<Object> buy(AccountId account, CharacterService service, String name, Purchase purchase) {
        List<Integer> wanted = purchase.colors();
        if (service.recolors() && (wanted == null || wanted.size() != COLOR_COUNT || wanted.contains(null))) {
            return ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_colors");
        }
        Colors colors = service.recolors()
                ? new Colors(Color.of(wanted.get(0)), Color.of(wanted.get(1)), Color.of(wanted.get(2)))
                : Colors.DEFAULT;
        Optional<Breed> breed = Optional.ofNullable(purchase.breed()).flatMap(Breed::fromId);
        return switch (services.buy(account, new Order(service, name, purchase.newName(), colors, breed))) {
            case ServiceReceipt.Done done -> ResponseEntity.ok(new Receipt(done.name().value(), done.balance()));
            case ServiceReceipt.NotForSale missing -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale");
            case ServiceReceipt.CharacterNotFound missing ->
                    ApiErrors.error(HttpStatus.NOT_FOUND, "character_not_found");
            case ServiceReceipt.InGame online -> ApiErrors.error(HttpStatus.CONFLICT, "character_in_game");
            case ServiceReceipt.InvalidName invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_name");
            case ServiceReceipt.InvalidBreed invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_breed");
            case ServiceReceipt.NameTaken taken -> ApiErrors.error(HttpStatus.CONFLICT, "name_taken");
            case ServiceReceipt.NotEnoughOgrines poor -> ApiErrors.error(HttpStatus.CONFLICT, "not_enough_ogrines");
        };
    }
}
