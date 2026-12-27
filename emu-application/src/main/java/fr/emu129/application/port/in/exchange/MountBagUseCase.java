package fr.emu129.application.port.in.exchange;

import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.MountBag;

/** Inventaire de la dragodinde équipée. Il se referme comme les autres fenêtres d'échange. */
public interface MountBagUseCase {

    /** Vide si le personnage n'a pas de dragodinde équipée, ou s'il est occupé. */
    Optional<MountBag> open(CharacterId characterId);

    /** L'inventaire de sa dragodinde est ouvert : les objets déplacés le concernent. */
    boolean isOpen(CharacterId characterId);

    /** Lui confie des exemplaires d'un objet du sac, autant qu'elle peut en porter. */
    void deposit(CharacterId characterId, long itemId, int quantity);

    /** Lui confie ces objets du sac ; seulement ceux dont elle porte déjà un exemplaire si onlyStored. */
    void depositAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds);

    /** Lui reprend des exemplaires d'un objet ; tous s'il en demande plus. */
    void withdraw(CharacterId characterId, long itemId, int quantity);
}
