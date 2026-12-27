package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/** Qui est marié à qui. */
public interface MarriageRepository {

    Optional<CharacterId> findSpouse(CharacterId id);

    /** Marie ces deux personnages, qui ne le sont pas encore. */
    void marry(CharacterId first, CharacterId second);

    /** Défait le mariage de ce personnage ; sans effet s'il n'est pas marié. */
    void divorce(CharacterId id);
}
