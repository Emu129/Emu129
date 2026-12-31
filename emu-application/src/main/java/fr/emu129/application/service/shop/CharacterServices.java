package fr.emu129.application.service.shop;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import fr.emu129.application.port.in.shop.CharacterService;
import fr.emu129.application.port.in.shop.CharacterServicesUseCase;
import fr.emu129.application.port.in.shop.ServiceReceipt;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.PlayerCharacter;

/** Change le nom, le sexe ou les couleurs d'un personnage hors du jeu, contre des ogrines. */
public final class CharacterServices implements CharacterServicesUseCase {

    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final OgrineTill till;
    private final Map<CharacterService, Long> prices;
    private final BiConsumer<CharacterId, Breed> breedChange;

    /**
     * @param prices      en ogrines ; un service absent ou à 0 n'est pas en vente
     * @param breedChange donne une autre classe à un personnage hors du jeu
     */
    public CharacterServices(CharacterRepository characters, PresenceRegistry presence, OgrineTill till,
                             Map<CharacterService, Long> prices, BiConsumer<CharacterId, Breed> breedChange) {
        this.breedChange = Objects.requireNonNull(breedChange, "breedChange");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.till = Objects.requireNonNull(till, "till");
        Map<CharacterService, Long> onSale = new EnumMap<>(CharacterService.class);
        prices.forEach((service, price) -> {
            if (price > 0) {
                onSale.put(service, price);
            }
        });
        this.prices = Collections.unmodifiableMap(onSale);
    }

    @Override
    public Map<CharacterService, Long> prices() {
        return prices;
    }

    @Override
    public List<PlayerCharacter> charactersOf(AccountId accountId) {
        return characters.findByAccount(accountId);
    }

    /** Un achat à la fois : deux personnages ne prennent pas le même nom au même instant. */
    @Override
    public synchronized ServiceReceipt buy(AccountId accountId, Order order) {
        CharacterService service = order.service();
        if (!prices.containsKey(service)) {
            return new ServiceReceipt.NotForSale();
        }
        Optional<PlayerCharacter> owned = characters.findByAccount(accountId).stream()
                .filter(character -> character.name().value().equalsIgnoreCase(order.character())).findFirst();
        if (owned.isEmpty()) {
            return new ServiceReceipt.CharacterNotFound();
        }
        PlayerCharacter character = owned.get();
        if (presence.find(character.id()).isPresent()) {
            return new ServiceReceipt.InGame();
        }
        CharacterName name = character.name();
        if (service.renames()) {
            Optional<CharacterName> wanted = CharacterName.parse(order.newName());
            if (wanted.isEmpty()) {
                return new ServiceReceipt.InvalidName();
            }
            if (characters.existsByName(wanted.get())) {
                return new ServiceReceipt.NameTaken();
            }
            name = wanted.get();
        }
        if (service.changesBreed() && order.newBreed().filter(breed -> breed != character.breed()).isEmpty()) {
            return new ServiceReceipt.InvalidBreed();
        }
        CharacterName finalName = name;
        boolean paid = till.sell(accountId, prices.get(service), OgrineReason.CHARACTER_SERVICE,
                detail(service, character.name(), name), () -> apply(character, order, finalName));
        return paid ? new ServiceReceipt.Done(name, till.balance(accountId)) : new ServiceReceipt.NotEnoughOgrines();
    }

    private void apply(PlayerCharacter character, Order order, CharacterName name) {
        CharacterService service = order.service();
        if (service.switchesGender() || service.recolors()) {
            Gender gender = service.switchesGender() ? opposite(character.gender()) : character.gender();
            Colors colors = service.recolors() ? order.newColors() : character.colors();
            characters.updateAppearance(character.id(), gender, colors);
        }
        if (service.changesBreed()) {
            breedChange.accept(character.id(), order.newBreed().orElseThrow());
        }
        if (service.renames()) {
            characters.updateName(character.id(), name);
        }
    }

    private static String detail(CharacterService service, CharacterName before, CharacterName after) {
        return service.label() + ", " + before.value() + (service.renames() ? " devient " + after.value() : "");
    }

    private static Gender opposite(Gender gender) {
        return gender == Gender.MALE ? Gender.FEMALE : Gender.MALE;
    }
}
