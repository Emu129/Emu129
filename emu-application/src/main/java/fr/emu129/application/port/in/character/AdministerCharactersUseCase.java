package fr.emu129.application.port.in.character;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildIdentity;

/** Les personnages vus par les maîtres du jeu depuis le site, en jeu ou non. */
public interface AdministerCharactersUseCase {

    enum Outcome {
        DONE,
        CHARACTER_NOT_FOUND,
        /** Un neutre n'a pas de grade. */
        NEUTRAL,
        INVALID_GRADE,
        INVALID_LEVEL,
        /** Son niveau ne change pas pendant un combat. */
        FIGHTING
    }

    record CharacterFile(PlayerCharacter character, String username, Optional<GuildIdentity> guild, boolean online) {
        public CharacterFile {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(username, "username");
            Objects.requireNonNull(guild, "guild");
        }
    }

    /** Tous les personnages, par nom. */
    List<CharacterFile> list();

    /** Comme la commande LEVEL : en baissant, il retire son équipement et repart de zéro. */
    Outcome changeLevel(CharacterId id, int level);

    /** Il rejoint ce camp et y repart de zéro ; rien ne change s'il en est déjà. */
    Outcome changeAlignment(CharacterId id, Alignment alignment);

    Outcome changeGrade(CharacterId id, int grade);
}
