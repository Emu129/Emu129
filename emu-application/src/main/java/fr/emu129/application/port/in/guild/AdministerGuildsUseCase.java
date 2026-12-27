package fr.emu129.application.port.in.guild;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildRights;

/**
 * Les guildes vues par les maîtres du jeu, depuis la console ou le site : ils n'ont besoin ni d'en être membres, ni
 * que les joueurs soient en jeu. Les joueurs en jeu voient aussitôt ce qui change.
 */
public interface AdministerGuildsUseCase {

    enum Outcome {
        DONE,
        GUILD_NOT_FOUND,
        CHARACTER_NOT_FOUND,
        NOT_A_MEMBER,
        ALREADY_IN_GUILD,
        /** Nom contraire aux règles du client. */
        INVALID_NAME,
        NAME_TAKEN,
        /** Le niveau de la guilde n'accepte pas plus de membres. */
        FULL,
        /** Le meneur ne change ni de rang ni de droits : il faut d'abord en nommer un autre. */
        LEADER_STAYS,
        INVALID_RANK,
        INVALID_LEVEL
    }

    /** Une guilde et ses membres, le meneur en premier. */
    record GuildFile(Guild guild, int level, int maxMembers, List<GuildMemberSheet> members) {
        public GuildFile {
            Objects.requireNonNull(guild, "guild");
            members = List.copyOf(members);
        }
    }

    /** Toutes les guildes, par nom. */
    List<GuildFile> list();

    Optional<GuildFile> find(GuildId id);

    /** La guilde de ce personnage ; vide s'il n'en a pas. */
    Optional<GuildFile> guildOf(CharacterId characterId);

    /** Celle qui porte ce nom, sans tenir compte des majuscules. */
    Optional<GuildFile> findByName(String name);

    /** Fonde une guilde sans guildalogemme, avec un blason encore libre choisi d'après son nom. */
    Outcome found(String name, CharacterId leader);

    /** Il entre dans la guilde sans invitation, au rang « À l'essai ». */
    Outcome addMember(GuildId id, CharacterId characterId);

    /** Il sort de sa guilde. Un meneur est remplacé ; la guilde disparaît avec son dernier membre. */
    Outcome removeMember(CharacterId characterId);

    /** Change son rang et garde ses droits ; au rang de meneur, l'ancien devient bras droit. */
    Outcome changeRank(CharacterId characterId, int rank);

    Outcome changeRights(CharacterId characterId, GuildRights rights);

    /** Porte la guilde au début de ce niveau. */
    Outcome changeLevel(GuildId id, int level);

    /** La dispense, ou non, du nombre minimal de membres. */
    Outcome waiveSize(GuildId id, boolean waived);

    Outcome rename(GuildId id, String name);

    /** Tous les membres en sortent et elle disparaît. */
    Outcome dissolve(GuildId id);
}
