package fr.emu129.domain.scene;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/** Garde une sortie de carte qu'un module n'ouvre pas à tout le monde. */
@FunctionalInterface
public interface ExitGuard {

    /** Pourquoi cette sortie lui est fermée, à lui dire ; vide si elle lui est ouverte. */
    Optional<String> refusal(CharacterId player);
}
