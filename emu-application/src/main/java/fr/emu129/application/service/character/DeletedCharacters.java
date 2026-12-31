package fr.emu129.application.service.character;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.DeletedCharacterStore;
import fr.emu129.application.port.out.DeletedCharacterStore.DeletedCharacter;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;

/** Garde un temps les personnages supprimés, puis les efface pour de bon. */
public final class DeletedCharacters {

    private final DeletedCharacterStore store;
    private final UnitOfWork unitOfWork;
    private final Clock clock;
    private final Duration kept;

    /** @param kept temps pendant lequel un personnage supprimé peut revenir */
    public DeletedCharacters(DeletedCharacterStore store, UnitOfWork unitOfWork, Clock clock, Duration kept) {
        this.store = Objects.requireNonNull(store, "store");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.kept = Objects.requireNonNull(kept, "kept");
    }

    public void delete(CharacterId id) {
        unitOfWork.run(() -> store.setAside(id, clock.instant()));
        eraseOld();
    }

    /** Ceux de ce compte qui peuvent encore revenir, les plus récents d'abord. */
    public List<DeletedCharacter> of(AccountId accountId) {
        eraseOld();
        return store.findByAccount(accountId);
    }

    /** Le dernier instant où il peut revenir. */
    public Instant lastChanceOf(DeletedCharacter deleted) {
        return deleted.deletedAt().plus(kept);
    }

    public void restore(CharacterId id, CharacterName name) {
        store.restore(id, name);
    }

    private void eraseOld() {
        store.eraseBefore(clock.instant().minus(kept));
    }
}
