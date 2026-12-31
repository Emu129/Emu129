package fr.emu129.application.service.bot;

import fr.emu129.domain.character.CharacterId;

/** Ce que les bots répondent aux joueurs qui les sollicitent, par les mêmes voies qu'un joueur. */
public interface BotRelations {

    /** Échange, artisanat à deux, groupe, guilde : tout ce qu'on vient de lui proposer. */
    void refuseInvitations(CharacterId bot);

    void refuseChallenge(CharacterId bot, CharacterId challenger);

    /** Il entre dans le groupe où on vient de l'inviter. */
    void joinParty(CharacterId bot);

    void leaveParty(CharacterId bot);

    boolean areTogether(CharacterId bot, CharacterId player);
}
