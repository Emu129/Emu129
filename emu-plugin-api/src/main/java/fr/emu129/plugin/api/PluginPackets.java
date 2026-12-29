package fr.emu129.plugin.api;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Les messages qu'un plugin échange avec le client, dans un format que lui seul connaît. */
public interface PluginPackets {

    /**
     * Reçoit les demandes du client qui commencent ainsi. Le serveur garde pour lui toutes celles qu'il connaît.
     *
     * @throws IllegalArgumentException si un autre plugin attend déjà ces demandes
     */
    void receive(String prefix, Listener listener);

    /** Envoie un message à ce joueur ; sans effet s'il n'est pas en jeu. */
    void send(CharacterId player, String packet);

    @FunctionalInterface
    interface Listener {

        /**
         * @param player  qui a envoyé la demande ; il est en jeu
         * @param content ce qui suit le préfixe : vient du client, à vérifier
         */
        void received(PlayerCharacter player, String content);
    }
}
