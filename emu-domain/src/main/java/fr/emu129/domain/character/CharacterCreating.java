package fr.emu129.domain.character;

import java.util.Objects;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.shared.VetoableEvent;

/**
 * Publié juste avant la création d'un personnage. Un abonné peut s'y opposer,
 * ou changer le niveau, les kamas et la position de départ.
 */
public final class CharacterCreating extends VetoableEvent {

    private final AccountId accountId;
    private final CharacterName name;
    private final Breed breed;
    private final Gender gender;
    private StartingConditions startingConditions;

    public CharacterCreating(AccountId accountId, CharacterName name, Breed breed, Gender gender,
                             StartingConditions startingConditions) {
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.name = Objects.requireNonNull(name, "name");
        this.breed = Objects.requireNonNull(breed, "breed");
        this.gender = Objects.requireNonNull(gender, "gender");
        this.startingConditions = Objects.requireNonNull(startingConditions, "startingConditions");
    }

    public AccountId accountId() {
        return accountId;
    }

    public CharacterName name() {
        return name;
    }

    public Breed breed() {
        return breed;
    }

    public Gender gender() {
        return gender;
    }

    public StartingConditions startingConditions() {
        return startingConditions;
    }

    public void changeStartingConditions(StartingConditions conditions) {
        this.startingConditions = Objects.requireNonNull(conditions, "conditions");
    }
}
