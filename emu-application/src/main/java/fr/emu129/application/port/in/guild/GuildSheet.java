package fr.emu129.application.port.in.guild;

import java.util.Objects;

import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildMember;

/**
 * La guilde d'un joueur, avec son niveau.
 *
 * @param member          le joueur qui la regarde
 * @param valid           elle a assez de membres pour ses percepteurs
 * @param experienceFloor expérience à laquelle commence son niveau
 * @param experienceCeiling expérience du niveau suivant, -1 au dernier
 */
public record GuildSheet(Guild guild, GuildMember member, boolean valid, int level, long experienceFloor,
                         long experienceCeiling) {

    public GuildSheet {
        Objects.requireNonNull(guild, "guild");
        Objects.requireNonNull(member, "member");
    }

    /** Points de caractéristiques à dépenser. */
    public int boostPoints() {
        return guild.boostPointsAt(level);
    }

    public int maxMountParks() {
        return Guild.maxParksAt(level);
    }
}
