package fr.emu129.domain.prison;

import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;

/**
 * Un joueur enfermé.
 *
 * @param city  la cité qui le retient
 * @param grade son grade quand il a été pris : c'est lui qui fixe sa peine
 */
public record Prisoner(CharacterId id, Alignment city, int grade, Instant since) {

    public Prisoner {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(since, "since");
    }
}
