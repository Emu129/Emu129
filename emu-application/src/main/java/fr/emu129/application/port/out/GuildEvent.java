package fr.emu129.application.port.out;

import java.util.Map;
import java.util.Objects;

import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildRights;

/** Ce que le client d'un joueur apprend de sa guilde sans l'avoir demandé. */
public sealed interface GuildEvent {

    /** La fenêtre de création s'ouvre. */
    record CreationOpened() implements GuildEvent {
    }

    /** Il lui manque l'objet nécessaire. */
    record CreationItemMissing() implements GuildEvent {
    }

    /** Il a déjà une guilde : il n'en crée pas d'autre. */
    record AlreadyInGuild() implements GuildEvent {
    }

    /** Sa guilde, et ce qu'il a le droit d'y faire. */
    record MembershipShown(GuildIdentity guild, GuildRights rights) implements GuildEvent {
        public MembershipShown {
            Objects.requireNonNull(guild, "guild");
            Objects.requireNonNull(rights, "rights");
        }
    }

    /** Des rangs changent de nom ; un nom vide rend celui d'origine. */
    record RanksRenamed(Map<Integer, String> names) implements GuildEvent {
        public RanksRenamed {
            names = Map.copyOf(names);
        }
    }

    /** Celui qui invite attend la réponse. */
    record InvitationSent(String invitedName) implements GuildEvent {
    }

    record InvitationReceived(long inviterId, String inviterName, String guildName) implements GuildEvent {
    }

    /** L'invité a accepté, vu par celui qui l'a invité. */
    record InvitationAccepted(String invitedName) implements GuildEvent {
    }

    /** L'invité a refusé, vu par celui qui l'a invité. */
    record InvitationRefused(String invitedName) implements GuildEvent {
    }

    /** L'invitation ne tient plus : sa fenêtre se ferme. */
    record InvitationClosed() implements GuildEvent {
    }

    /** Il vient d'entrer dans la guilde. */
    record Welcomed() implements GuildEvent {
    }

    /** Un membre arrive ou change. */
    record MemberChanged(GuildMemberSheet member) implements GuildEvent {
        public MemberChanged {
            Objects.requireNonNull(member, "member");
        }
    }

    /** Un membre n'est plus dans la guilde. */
    record MemberGone(long characterId) implements GuildEvent {
    }

    /** Un membre l'a exclu. */
    record Banished(String authorName) implements GuildEvent {
    }

    /** Le meneur n'est plus là : un autre membre prend sa place. */
    record LeaderReplaced(String leaderName, String guildName) implements GuildEvent {
    }
}
