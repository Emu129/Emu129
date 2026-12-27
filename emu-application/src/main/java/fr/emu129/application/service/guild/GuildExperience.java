package fr.emu129.application.service.guild;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildExperienceShare;

/** Partage l'expérience de combat d'un vainqueur avec sa guilde. */
@FunctionalInterface
public interface GuildExperience {

    /** Personne n'a de guilde : chacun garde toute son expérience. */
    GuildExperience NONE = (characterId, level, won) -> new GuildExperienceShare(won, 0);

    GuildExperienceShare share(CharacterId characterId, int level, long won);
}
