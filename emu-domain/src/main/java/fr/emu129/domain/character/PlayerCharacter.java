package fr.emu129.domain.character;

import java.util.Objects;

import fr.emu129.domain.account.AccountId;

/** Un personnage existant (nommé ainsi pour ne pas masquer java.lang.Character). */
public record PlayerCharacter(
        CharacterId id,
        AccountId accountId,
        CharacterName name,
        Breed breed,
        Gender gender,
        Level level,
        Progress progress,
        Colors colors,
        Kamas kamas,
        MapPosition position) {

    public PlayerCharacter {
        Objects.requireNonNull(id, "id");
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

    public PlayerCharacter movedTo(MapPosition newPosition) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, newPosition);
    }

    public PlayerCharacter withKamas(Kamas newKamas) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, newKamas, position);
    }

    public int skin() {
        return breed.skinFor(gender);
    }

    public boolean belongsTo(AccountId account) {
        return accountId.equals(account);
    }

    public boolean requiresSecretAnswerForDeletion() {
        return level.value() >= CharacterRules.SECRET_ANSWER_LEVEL;
    }
}
