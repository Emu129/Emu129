package fr.emu129.application.port.in.community;

import java.util.List;

import fr.emu129.domain.guild.GuildEmblem;

/**
 * Les classements du serveur, ouverts à tous. Les comptes bannis n'y sont pas, ni les maîtres du jeu quand le serveur les
 * masque ; les bots n'y sont que si on les demande, et rien n'y dit à quel compte est un personnage.
 */
public interface BrowseLadderUseCase {

    int PAGE_SIZE = 50;

    /**
     * @param breed numéro d'une classe, 0 pour toutes : le rang est alors celui dans la classe
     * @param bots  les bots ont leur rang parmi les joueurs
     */
    Page<CharacterEntry> characters(int breed, boolean bots, int page);

    Page<GuildEntry> guilds(int page);

    /**
     * Les métiers du jeu, par nom.
     *
     * @param bots les bots comptent parmi ceux qui les exercent
     */
    List<JobView> jobs(boolean bots);

    /** Ceux qui exercent ce métier, du plus expérimenté au moins expérimenté. */
    Page<JobEntry> job(int jobId, boolean bots, int page);

    /** Ceux qui ont des points de succès. */
    Page<AchievementEntry> achievements(int page);

    /**
     * Une page de résultats.
     *
     * @param page    commence à 1
     * @param hasBots ce classement a des bots, montrés ou non
     */
    record Page<T>(List<T> results, int page, int pageCount, int total, boolean hasBots) {

        public Page {
            results = List.copyOf(results);
        }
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
