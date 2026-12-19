package fr.emu129.domain.mount;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.item.Stats;

/**
 * Une dragodinde. Elle appartient à un personnage et se trouve équipée, à l'étable d'un enclos ou dans un
 * certificat. Comme en 1.29, ses bonus (selon sa race et son niveau) ne comptent que lorsqu'on la chevauche.
 *
 * @param parkMapId carte de l'enclos dont elle occupe l'étable ; vide ailleurs
 * @param ridden    son propriétaire la chevauche (elle est alors équipée)
 * @param chameleon capacité « caméléone » : chevauchée, elle prend les couleurs de son cavalier
 */
public record Mount(MountId id, CharacterId owner, MountModel model, String name, Gender gender, int level,
                    long experience, MountPlace place, OptionalInt parkMapId, boolean ridden,
                    boolean chameleon) {

    public static final int MAX_LEVEL = 100;
    /** Niveau qu'il faut à un personnage pour monter une dragodinde. */
    public static final int RIDER_MIN_LEVEL = 60;
    /** Capacité « caméléone » du client (fichier rides, RIA[9]). */
    public static final int CHAMELEON_ABILITY = 9;
    public static final String DEFAULT_NAME = "SansNom";
    public static final int MAX_NAME_LENGTH = 20;
    /** Énergie : 1000 plus 90 par niveau ; elle reste pleine tant que l'usure n'existe pas. */
    private static final int BASE_ENERGY = 1000;
    private static final int ENERGY_PER_LEVEL = 90;
    private static final int BASE_PODS = 500;
    private static final int PODS_PER_LEVEL = 15;

    public Mount {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(place, "place");
        Objects.requireNonNull(parkMapId, "parkMapId");
        if (level < 1 || level > MAX_LEVEL || experience < 0) {
            throw new IllegalArgumentException("Invalid mount level " + level + " / experience " + experience);
        }
        if (parkMapId.isPresent() != (place == MountPlace.STABLE)) {
            throw new IllegalArgumentException("Only a stabled mount has a park: " + place + " " + parkMapId);
        }
        if (ridden && place != MountPlace.EQUIPPED) {
            throw new IllegalArgumentException("Only an equipped mount can be ridden: " + place);
        }
    }

    /** Bonus donnés à son cavalier. */
    public Stats bonus() {
        return model.bonusAt(level);
    }

    public int maxEnergy() {
        return BASE_ENERGY + level * ENERGY_PER_LEVEL;
    }

    public int maxPods() {
        return BASE_PODS + level * PODS_PER_LEVEL;
    }

    public boolean isStabledIn(int mapId) {
        return parkMapId.isPresent() && parkMapId.getAsInt() == mapId;
    }

    /** Équipée par ce personnage, qui ne la chevauche pas encore. */
    public Mount equippedBy(CharacterId rider) {
        return new Mount(id, rider, model, name, gender, level, experience, MountPlace.EQUIPPED, OptionalInt.empty(),
                false, chameleon);
    }

    /** Laissée à l'étable de cet enclos par ce personnage. */
    public Mount stabledIn(int mapId, CharacterId keeper) {
        return new Mount(id, keeper, model, name, gender, level, experience, MountPlace.STABLE, OptionalInt.of(mapId),
                false, chameleon);
    }

    public Mount certified() {
        return new Mount(id, owner, model, name, gender, level, experience, MountPlace.CERTIFICATE,
                OptionalInt.empty(), false, chameleon);
    }

    public Mount riding(boolean newRidden) {
        return new Mount(id, owner, model, name, gender, level, experience, place, parkMapId, newRidden,
                chameleon);
    }

    public Mount named(String newName) {
        return new Mount(id, owner, model, cleanName(newName), gender, level, experience, place, parkMapId, ridden,
                chameleon);
    }

    /** Gagne de l'expérience et monte les niveaux atteints, jusqu'au niveau maximal. */
    public Mount gainingExperience(long gained, ExperienceTable table) {
        if (gained <= 0) {
            return this;
        }
        long total = experience + gained;
        int reached = level;
        while (reached < MAX_LEVEL && reached < table.size() && table.floorOf(new Level(reached + 1)) <= total) {
            reached++;
        }
        return new Mount(id, owner, model, name, gender, reached, total, place, parkMapId, ridden, chameleon);
    }

    /** Placée directement à ce niveau, au début de son expérience (maître du jeu). */
    public Mount atLevel(int newLevel, ExperienceTable table) {
        return new Mount(id, owner, model, name, gender, newLevel, table.floorOf(new Level(newLevel)), place,
                parkMapId, ridden, chameleon);
    }

    /** Rendue caméléone, ou ramenée à ses propres couleurs (maître du jeu). */
    public Mount withChameleon(boolean newChameleon) {
        return new Mount(id, owner, model, name, gender, level, experience, place, parkMapId, ridden, newChameleon);
    }

    /**
     * Nom choisi par le joueur : les caractères qui casseraient le protocole sont retirés, la longueur est
     * limitée ; un nom vide redevient le nom par défaut.
     */
    public static String cleanName(String raw) {
        String cleaned = raw.replaceAll("[:;|~,<>\\p{Cntrl}]", "").strip();
        if (cleaned.length() > MAX_NAME_LENGTH) {
            cleaned = cleaned.substring(0, MAX_NAME_LENGTH).strip();
        }
        return cleaned.isEmpty() ? DEFAULT_NAME : cleaned;
    }
}
