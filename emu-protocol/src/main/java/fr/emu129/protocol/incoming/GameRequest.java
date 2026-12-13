package fr.emu129.protocol.incoming;

/** Messages du serveur de jeu. */
public sealed interface GameRequest extends ClientMessage {

    /** AT : ticket reçu du serveur de connexion. */
    record Ticket(String value) implements GameRequest {
    }

    /** AV : région du compte. */
    record Region() implements GameRequest {
    }

    /** Ai, Ag, Ak : identifiant machine, cadeaux, clé ; reçus mais sans effet ici. */
    record Acknowledged(String prefix) implements GameRequest {
    }

    /** Af : position dans la file d'attente. */
    record QueueStatus() implements GameRequest {
    }

    /** AL : liste des personnages. */
    record CharacterList() implements GameRequest {
    }

    /** AP : nom aléatoire. */
    record RandomName() implements GameRequest {
    }

    /** AA : création ; couleurs en décimal, -1 pour la couleur par défaut. */
    record CharacterCreation(String name, int breedId, int genderId,
                             int primaryColor, int secondaryColor, int tertiaryColor) implements GameRequest {
    }

    /** AD : suppression, avec la réponse secrète éventuelle. */
    record CharacterDeletion(long characterId, String secretAnswer) implements GameRequest {
    }

    /** AS : sélection. */
    record CharacterSelection(long characterId) implements GameRequest {
    }

    /** ping / qping : mesure de latence. */
    record Ping(boolean quick) implements GameRequest {
    }
}
