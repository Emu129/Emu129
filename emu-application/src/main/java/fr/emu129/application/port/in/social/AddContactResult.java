package fr.emu129.application.port.in.social;

/** Issue d'un ajout à la liste d'amis ou d'ennemis. */
public sealed interface AddContactResult {

    record Added(Contact contact) implements AddContactResult {
    }

    /** Aucun personnage ni compte de ce nom. */
    record NotFound() implements AddContactResult {
    }

    /** On ne s'ajoute pas soi-même. */
    record Self() implements AddContactResult {
    }

    record AlreadyListed() implements AddContactResult {
    }

    record ListFull() implements AddContactResult {
    }
}
