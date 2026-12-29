package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;

/** Tous les personnages et toutes les guildes du serveur, lus d'un bloc pour les pages publiques du site. */
public interface CommunitySource {

    Snapshot load();

    record Snapshot(List<CharacterRow> characters, List<JobRow> jobs, List<AchievementRow> achievements,
                    List<GuildRow> guilds, List<MemberRow> members) {

        public Snapshot {
            characters = List.copyOf(characters);
            jobs = List.copyOf(jobs);
            achievements = List.copyOf(achievements);
            guilds = List.copyOf(guilds);
            members = List.copyOf(members);
        }
    }

    /** @param breed numéro de sa classe ; gender 0 pour un homme, 1 pour une femme, comme dans le client */
    record CharacterRow(CharacterId id, AccountId account, String name, int breed, int gender, int level,
                        long experience) {
    }

    record JobRow(CharacterId character, int jobId, int level, long experience) {
    }

    record AchievementRow(CharacterId character, int achievementId, Instant earnedAt) {
    }

    record GuildRow(GuildId id, String name, GuildEmblem emblem, long experience) {
    }

    record MemberRow(CharacterId character, GuildId guild, int rank) {
    }
}
