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

    /** Masque ou montre la page d'un personnage ; sans effet s'il n'existe plus. */
    void hideProfile(CharacterId character, boolean hidden);

    record Snapshot(List<CharacterRow> characters, List<JobRow> jobs, List<AchievementRow> achievements,
                    List<GuildRow> guilds, List<MemberRow> members, List<EquipmentRow> equipment) {

        public Snapshot {
            characters = List.copyOf(characters);
            jobs = List.copyOf(jobs);
            achievements = List.copyOf(achievements);
            guilds = List.copyOf(guilds);
            members = List.copyOf(members);
            equipment = List.copyOf(equipment);
        }
    }

    /**
     * @param breed  numéro de sa classe
     * @param gender 0 pour un homme, 1 pour une femme, comme dans le client
     * @param colors ses trois couleurs ; {@link #DEFAULT_COLOR} pour celle de sa classe
     * @param hidden le joueur a masqué la page de ce personnage
     */
    record CharacterRow(CharacterId id, AccountId account, String name, int breed, int gender, int level,
                        long experience, List<Integer> colors, boolean hidden) {

        public static final int DEFAULT_COLOR = -1;

        public CharacterRow {
            colors = List.copyOf(colors);
        }
    }

    record JobRow(CharacterId character, int jobId, int level, long experience) {
    }

    record AchievementRow(CharacterId character, int achievementId, Instant earnedAt) {
    }

    record GuildRow(GuildId id, String name, GuildEmblem emblem, long experience) {
    }

    /** Un objet porté. */
    record EquipmentRow(CharacterId character, int position, int templateId) {
    }

    record MemberRow(CharacterId character, GuildId guild, int rank) {
    }
}
