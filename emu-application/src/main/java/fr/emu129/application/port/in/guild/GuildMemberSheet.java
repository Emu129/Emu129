package fr.emu129.application.port.in.guild;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.item.Accessories;

/**
 * Un membre tel que le montre la fenêtre de guilde.
 *
 * @param hoursAway        heures depuis sa dernière connexion ; 0 s'il est en jeu
 * @param achievementScore ses points de succès
 */
public record GuildMemberSheet(PlayerCharacter character, GuildMember member, Accessories accessories,
                               Presence presence, long hoursAway, int achievementScore) {

    public enum Presence { OFFLINE, ONLINE, FIGHTING }

    public GuildMemberSheet {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(presence, "presence");
    }
}
