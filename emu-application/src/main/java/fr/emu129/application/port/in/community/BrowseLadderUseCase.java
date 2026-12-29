package fr.emu129.application.port.in.community;

import java.util.List;

import fr.emu129.domain.guild.GuildEmblem;

/**
 * Les classements du serveur, ouverts à tous. Les maîtres du jeu et les comptes bannis n'y sont pas, et rien n'y dit à
 * quel compte est un personnage.
 */
public interface BrowseLadderUseCase {

    int PAGE_SIZE = 50;

    /** @param breed numéro d'une classe, 0 pour toutes : le rang est alors celui dans la classe */
    Page<CharacterEntry> characters(int breed, int page);

    Page<GuildEntry> guilds(int page);

    /** Les métiers du jeu, par nom. */
    List<JobView> jobs();

    /** Ceux qui exercent ce métier, du plus expérimenté au moins expérimenté. */
    Page<JobEntry> job(int jobId, int page);

    /** Ceux qui ont des points de succès. */
    Page<AchievementEntry> achievements(int page);

    /** Une page de résultats ; page commence à 1. */
    record Page<T>(List<T> results, int page, int pageCount, int total) {

        public Page {
            results = List.copyOf(results);
        }
    }

    /** @param guild sa guilde, ou null */
    record CharacterView(String name, int breed, int gender, int level, GuildLink guild) {
    }

    record GuildLink(long id, String name) {
    }

    record CharacterEntry(int rank, CharacterView character, long experience) {
    }

    /** @param members ses membres, sans ceux que le classement ne montre pas */
    record GuildEntry(int rank, long id, String name, GuildEmblem emblem, int level, long experience, int members) {
    }

    /** @param practitioners combien de personnages l'exercent */
    record JobView(int id, String name, int practitioners) {
    }

    record JobEntry(int rank, CharacterView character, int level, long experience) {
    }

    record AchievementEntry(int rank, CharacterView character, int points, int achievements) {
    }
}
