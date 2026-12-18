package fr.emu129.application.port.in.chat;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/**
 * Commandes tapées dans le tchat, préfixées par « ! » : le client 1.29 garde pour lui toutes celles en « / » et
 * n'envoie jamais au serveur celles qu'il ne connaît pas.
 */
@FunctionalInterface
public interface ChatCommandUseCase {

    /**
     * @return vide si le texte n'est pas une commande connue et permise à ce personnage : il reste alors un message
     *         de tchat ordinaire
     */
    Optional<ChatCommandReply> run(CharacterId speaker, String text);
}
