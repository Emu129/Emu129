package fr.emu129.application.service.shop;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.shop.CharacterRestorationUseCase;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DeletedCharacterStore.DeletedCharacter;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.application.service.character.DeletedCharacters;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;

/** Rend un personnage supprimé depuis peu, avec son niveau et ses objets, s'il reste un emplacement au compte. */
public final class CharacterRestoration implements CharacterRestorationUseCase {

    private final CharacterRepository characters;
    private final DeletedCharacters deleted;
    private final CharacterSlots slots;
    private final CharacterCounts counts;
    private final OgrineTill till;
    private final long price;

    /** @param price en ogrines ; 0 : pas en vente */
    public CharacterRestoration(CharacterRepository characters, DeletedCharacters deleted, CharacterSlots slots,
                                CharacterCounts counts, OgrineTill till, long price) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.deleted = Objects.requireNonNull(deleted, "deleted");
        this.slots = Objects.requireNonNull(slots, "slots");
        this.counts = Objects.requireNonNull(counts, "counts");
        this.till = Objects.requireNonNull(till, "till");
        this.price = price;
    }

    @Override
    public Optional<Offer> offerTo(AccountId accountId) {
        if (price <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Offer(price, deleted.of(accountId).stream()
                .map(found -> new Restorable(found.character(), deleted.lastChanceOf(found),
                        characters.existsByName(found.character().name()))).toList()));
    }

    /** Un achat à la fois : un personnage ne revient pas deux fois. */
    @Override
    public synchronized ShopReceipt restore(AccountId accountId, CharacterId id, Optional<String> newName) {
        Outcome outcome = outcome(accountId, id, newName);
        if (outcome == Outcome.DONE) {
            counts.refresh(accountId);
        }
        return new ShopReceipt(outcome, till.balance(accountId));
    }

    private Outcome outcome(AccountId accountId, CharacterId id, Optional<String> newName) {
        if (price <= 0) {
            return Outcome.NOT_FOR_SALE;
        }
        Optional<DeletedCharacter> found = deleted.of(accountId).stream()
                .filter(candidate -> candidate.character().id().equals(id)).findFirst();
        if (found.isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        if (characters.countByAccount(accountId) >= slots.of(accountId)) {
            return Outcome.ACCOUNT_FULL;
        }
        CharacterName former = found.get().character().name();
        Optional<CharacterName> name = newName.isEmpty() ? Optional.of(former) : CharacterName.parse(newName.get());
        if (name.isEmpty()) {
            return Outcome.INVALID_NAME;
        }
        if (characters.existsByName(name.get())) {
            return Outcome.NAME_TAKEN;
        }
        String detail = "Restauration, " + former.value()
                + (name.get().equals(former) ? "" : " devient " + name.get().value());
        boolean paid = till.sell(accountId, price, OgrineReason.CHARACTER_SERVICE, detail,
                () -> deleted.restore(id, name.get()));
        return paid ? Outcome.DONE : Outcome.NOT_ENOUGH_OGRINES;
    }
}
