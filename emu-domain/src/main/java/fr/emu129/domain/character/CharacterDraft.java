package fr.emu129.domain.character;

import java.util.Objects;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.world.MapPosition;

/** Personnage prêt à être enregistré : tout sauf l'identifiant. */
public record CharacterDraft(
        AccountId accountId,
        CharacterName name,
        Breed breed,
        Gender gender,
        Level level,
        Progress progress,
        Colors colors,
        Kamas kamas,
        MapPosition position) {

    public CharacterDraft {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(breed, "breed");
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(colors, "colors");
        Objects.requireNonNull(kamas, "kamas");
        Objects.requireNonNull(position, "position");
    }

    public PlayerCharacter withId(CharacterId id) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, position);
    }
}
