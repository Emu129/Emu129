package fr.emu129.domain.guild;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Une guilde. Son niveau vient de son expérience : voir {@link GuildLevels}.
 *
 * @param note            le message du jour, au-dessus de la liste des membres
 * @param information     la page d'informations
 * @param rankNames       rangs que le meneur a renommés, par numéro
 * @param sizeWaived      un maître du jeu la dispense du nombre minimal de membres
 */
public record Guild(GuildId id, GuildName name, GuildEmblem emblem, long experience, GuildBoosts boosts,
                    GuildText note, GuildText information, Map<Integer, String> rankNames, boolean sizeWaived) {

    /** En dessous, le client n'ouvre que les onglets Membres et Informations. */
    public static final int DEFAULT_MIN_MEMBERS = 10;
    /** L'objet que consomme la création d'une guilde : une Guildalogemme. */
    public static final int CREATION_ITEM = 1575;
    private static final int BASE_MAX_MEMBERS = 40;
    private static final int POINTS_PER_LEVEL = 5;
    private static final int BASE_HIRE_COST = 1000;
    private static final int HIRE_COST_PER_LEVEL = 10;
    private static final int LEVELS_PER_PARK = 10;
    private static final int LEVELS_PER_HOUSE = 10;
    /** Lettres, espaces, apostrophes et tirets, de 3 à 20 caractères : ce que la fenêtre du client laisse écrire. */
    private static final String RANK_NAME = "[\\p{L} '\\-]{3,20}";

    public Guild {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(emblem, "emblem");
        Objects.requireNonNull(boosts, "boosts");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(information, "information");
        rankNames = Map.copyOf(rankNames);
    }

    public static Guild founded(GuildId id, GuildName name, GuildEmblem emblem) {
        return new Guild(id, name, emblem, 0, GuildBoosts.NONE, GuildText.EMPTY, GuildText.EMPTY, Map.of(), false);
    }

    public static int maxMembersAt(int level) {
        return BASE_MAX_MEMBERS + level;
    }

    public static int maxParksAt(int level) {
        return level / LEVELS_PER_PARK;
    }

    /** Maisons que ses membres peuvent partager avec elle. */
    public static int maxHousesAt(int level) {
        return level / LEVELS_PER_HOUSE;
    }

    /** Kamas que coûte la pose d'un percepteur. */
    public static int hireCostAt(int level) {
        return BASE_HIRE_COST + HIRE_COST_PER_LEVEL * level;
    }

    public static boolean isRankName(String name) {
        return name.matches(RANK_NAME);
    }

    public GuildIdentity identity() {
        return new GuildIdentity(id, name, emblem);
    }

    /**
     * Assez de membres pour que le client affiche toute la guilde, améliorer ses percepteurs et en poser.
     *
     * @param required le minimum de ce serveur
     */
    public boolean isValidWith(int members, int required) {
        return sizeWaived || members >= required;
    }

    /** Points de caractéristiques qu'il lui reste : cinq par niveau gagné. */
    public int boostPointsAt(int level) {
        return Math.max(0, POINTS_PER_LEVEL * (level - 1) - boosts.spent());
    }

    public Guild withName(GuildName renamed) {
        return new Guild(id, renamed, emblem, experience, boosts, note, information, rankNames, sizeWaived);
    }

    public Guild withExperience(long total) {
        return new Guild(id, name, emblem, total, boosts, note, information, rankNames, sizeWaived);
    }

    public Guild withBoosts(GuildBoosts improved) {
        return new Guild(id, name, emblem, experience, improved, note, information, rankNames, sizeWaived);
    }

    public Guild withNote(GuildText written) {
        return new Guild(id, name, emblem, experience, boosts, written, information, rankNames, sizeWaived);
    }

    public Guild withInformation(GuildText written) {
        return new Guild(id, name, emblem, experience, boosts, note, written, rankNames, sizeWaived);
    }

    /** @param renamed nouveaux noms par rang ; un nom vide rend celui d'origine */
    public Guild withRankNames(Map<Integer, String> renamed) {
        Map<Integer, String> names = new TreeMap<>(rankNames);
        renamed.forEach((rank, newName) -> {
            if (newName.isEmpty()) {
                names.remove(rank);
            } else {
                names.put(rank, newName);
            }
        });
        return new Guild(id, name, emblem, experience, boosts, note, information, names, sizeWaived);
    }

    public Guild withSizeWaived(boolean waived) {
        return new Guild(id, name, emblem, experience, boosts, note, information, rankNames, waived);
    }
}
