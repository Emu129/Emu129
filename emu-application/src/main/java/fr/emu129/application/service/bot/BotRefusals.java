package fr.emu129.application.service.bot;

import fr.emu129.domain.character.CharacterId;

/** Ce que les bots répondent aux joueurs qui les sollicitent : toujours non, par les mêmes voies qu'un joueur. */
public interface BotRefusals {

    /** Échange, artisanat à deux, groupe, guilde : tout ce qu'on vient de lui proposer. */
    void refuseInvitations(CharacterId bot);

    void refuseChallenge(CharacterId bot, CharacterId challenger);
}
