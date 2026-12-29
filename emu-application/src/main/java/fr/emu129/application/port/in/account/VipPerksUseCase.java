package fr.emu129.application.port.in.account;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/** Ce que l'abonnement VIP permet de faire depuis n'importe où. */
public interface VipPerksUseCase {

    /** @return pourquoi ce joueur ne peut pas s'en servir maintenant ; vide s'il le peut */
    Optional<String> refusal(CharacterId characterId, Perk perk);

    enum Perk {
        /** Ouvrir sa banque sans aller voir un banquier. */
        BANK,
        /** Ouvrir la liste des zaaps sans être devant l'un d'eux. */
        ZAAP
    }
}
