package fr.emu129.application.port.in.shop;

import fr.emu129.domain.character.CharacterName;

/** Issue de l'achat d'un service pour un personnage. Sauf {@link Done}, rien n'est débité. */
public sealed interface ServiceReceipt {

    /** @param name nom du personnage, le nouveau s'il en a changé */
    record Done(CharacterName name, long balance) implements ServiceReceipt {
    }

    record NotForSale() implements ServiceReceipt {
    }

    record CharacterNotFound() implements ServiceReceipt {
    }

    /** Le personnage est en jeu : son client et les autres joueurs garderaient l'ancienne apparence. */
    record InGame() implements ServiceReceipt {
    }

    record InvalidName() implements ServiceReceipt {
    }

    record NameTaken() implements ServiceReceipt {
    }

    /** Une classe inconnue, ou celle qu'il a déjà. */
    record InvalidBreed() implements ServiceReceipt {
    }

    record NotEnoughOgrines() implements ServiceReceipt {
    }
}
