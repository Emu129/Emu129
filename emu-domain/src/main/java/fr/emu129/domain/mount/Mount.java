package fr.emu129.domain.mount;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Stats;

/**
 * Une dragodinde. Elle appartient à un personnage et se trouve équipée, à l'étable d'un enclos, en liberté dans cet
 * enclos ou dans un certificat. Comme en 1.29, ses bonus (selon sa race et son niveau) ne comptent que lorsqu'on la
 * chevauche.
 *
 * @param parkMapId  carte de l'enclos dont elle occupe l'étable, ou qu'elle parcourt ; vide ailleurs
 * @param ridden     son propriétaire la chevauche (elle est alors équipée)
 * @param abilities  ses capacités
 * @param parkCellId sa cellule quand elle est en liberté dans l'enclos ; vide ailleurs
 * @param gauges     ses jauges, ramenées aux maximums de sa race et de son niveau
 * @param breeding   ses ancêtres et sa reproduction
 */
public record Mount(MountId id, CharacterId owner, MountModel model, String name, Gender gender, int level,
                    long experience, MountPlace place, OptionalInt parkMapId, boolean ridden,
                    Set<MountAbility> abilities, OptionalInt parkCellId, MountGauges gauges, Breeding breeding) {

    public static final int MAX_LEVEL = 100;
    /** Niveau qu'il faut à un personnage pour monter une dragodinde. */
    public static final int RIDER_MIN_LEVEL = 60;
    public static final String DEFAULT_NAME = "SansNom";
    public static final int MAX_NAME_LENGTH = 20;
    /** Énergie : plus sa génération est haute, plus elle en a, à la naissance comme à chaque niveau. */
    private static final int BASE_ENERGY = 1000;
    private static final int ENERGY_PER_GENERATION = 100;
    private static final int ENERGY_PER_LEVEL = 10;
    private static final int ENERGY_PER_LEVEL_AND_GENERATION = 5;
    /** Niveau auquel une dragodinde d'élevage devient féconde ; une sauvage l'est dès le premier. */
    private static final int FERTILE_LEVEL = 5;
    /** Il faut autant d'amour et d'endurance pour s'accoupler, et c'est ce que l'accouplement coûte. */
    private static final int MATING_COST = 7_500;
    private static final int BASE_PODS = 500;
    private static final int PODS_PER_LEVEL = 15;
    private static final int CARRIER_PODS_PER_LEVEL = 25;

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
        Objects.requireNonNull(parkCellId, "parkCellId");
        Objects.requireNonNull(gauges, "gauges");
        Objects.requireNonNull(breeding, "breeding");
        if (parkMapId.isPresent() != (place == MountPlace.STABLE || place == MountPlace.PARK)) {
            throw new IllegalArgumentException("Only a stabled or parked mount has a park: " + place + " " + parkMapId);
        }
        if (parkCellId.isPresent() != (place == MountPlace.PARK)) {
            throw new IllegalArgumentException("Only a parked mount stands on a cell: " + place + " " + parkCellId);
        }
        if (ridden && place != MountPlace.EQUIPPED) {
            throw new IllegalArgumentException("Only an equipped mount can be ridden: " + place);
        }
        abilities = Set.copyOf(abilities);
        gauges = gauges.within(maxEnergy(model, level, abilities), model.maxMaturity());
    }

    /** Une dragodinde adulte et en pleine forme, sans capacité, hors d'un enclos. */
    public Mount(MountId id, CharacterId owner, MountModel model, String name, Gender gender, int level,
                 long experience, MountPlace place, OptionalInt parkMapId, boolean ridden) {
        this(id, owner, model, name, gender, level, experience, place, parkMapId, ridden, Set.of(),
                OptionalInt.empty(), MountGauges.ADULT, Breeding.NONE);
    }

    /** Bonus donnés à son cavalier. */
    public Stats bonus() {
        return model.bonusAt(level);
    }

    public int maxEnergy() {
        return maxEnergy(model, level, abilities);
    }

    private static int maxEnergy(MountModel model, int level, Set<MountAbility> abilities) {
        int rank = model.generation() - 1;
        int energy = BASE_ENERGY + rank * ENERGY_PER_GENERATION
                + level * (ENERGY_PER_LEVEL + rank * ENERGY_PER_LEVEL_AND_GENERATION);
        return abilities.contains(MountAbility.TIRELESS) ? 2 * energy : energy;
    }

    /** Elle a fini de grandir : elle peut porter un cavalier. */
    public boolean adult() {
        return gauges.maturity() >= model.maxMaturity();
    }

    /** Sa taille en pour cent de celle d'une adulte : petite, puis moyenne à mi-maturité. */
    public int size() {
        if (adult()) {
            return 100;
        }
        return gauges.maturity() * 2 < model.maxMaturity() ? 50 : 75;
    }

    /** Adulte, avec assez de forces pour porter un cavalier. Une sauvage n'en accepte aucun. */
    public boolean mountable() {
        return adult() && !worn() && !model.wild();
    }

    /** Sans énergie ou épuisée : elle refuse d'avancer. */
    public boolean worn() {
        return gauges.energy() == 0 || gauges.exhausted();
    }

    public int maxPods() {
        return BASE_PODS + level * (has(MountAbility.CARRIER) ? CARRIER_PODS_PER_LEVEL : PODS_PER_LEVEL);
    }

    public boolean isStabledIn(int mapId) {
        return place == MountPlace.STABLE && parkMapId.isPresent() && parkMapId.getAsInt() == mapId;
    }

    public boolean isParkedIn(int mapId) {
        return place == MountPlace.PARK && parkMapId.isPresent() && parkMapId.getAsInt() == mapId;
    }

    /** La même, avec la fatigue qu'il lui reste à cet instant. */
    public Mount restedAt(Instant now) {
        return with(gauges.restedAt(now));
    }

    public Mount with(MountGauges newGauges) {
        return newGauges.equals(gauges) ? this : new Mount(id, owner, model, name, gender, level, experience, place,
                parkMapId, ridden, abilities, parkCellId, newGauges, breeding);
    }

    /**
     * Elle se sert d'un objet d'élevage.
     *
     * @return vide si elle n'en tire rien : épuisée, d'une humeur qui ne s'y prête pas, jauge déjà pleine, ou
     *         féconde : elle ne pense plus qu'à s'accoupler
     */
    public Optional<Mount> using(BreedingItem item, Instant now) {
        MountGauges rested = gauges.restedAt(now);
        return !fertile() && rested.enjoys(item.kind(), maxEnergy(), model.maxMaturity())
                ? Optional.of(with(rested.using(item, gainFrom(item), gender == Gender.FEMALE, now)))
                : Optional.empty();
    }

    /** Ce que lui apporte un usage de cet objet, selon ses capacités. */
    private int gainFrom(BreedingItem item) {
        boolean gifted = switch (item.kind()) {
            case MANGER -> has(MountAbility.TIRELESS);
            case LIGHTNING_THROWER -> has(MountAbility.ENDURING);
            case DRAGOBUTT -> has(MountAbility.LOVING);
            case DRINKING_TROUGH -> has(MountAbility.PRECOCIOUS);
            case SLAPPER, STROKER -> false;
        };
        return gifted ? 2 * item.gain() : item.gain();
    }

    /** Prête à s'accoupler. */
    public boolean fertile() {
        return breeding.possible() && adult() && gauges.love() >= MATING_COST && gauges.stamina() >= MATING_COST
                && (model.wild() || level >= FERTILE_LEVEL);
    }

    public boolean canMateWith(Mount other) {
        return gender != other.gender && fertile() && other.fertile();
    }

    /** Une femelle fécondée par ce mâle. */
    public Mount fertilizedBy(Mount male, Instant now) {
        return with(gauges.afterMating(MATING_COST))
                .with(breeding.expecting(new Pregnancy(now, MountParent.of(male))));
    }

    /** Un mâle qui vient de féconder une femelle. */
    public Mount havingMated() {
        return with(gauges.afterMating(MATING_COST)).with(breeding.onceMore());
    }

    /** Sa gestation est finie, que ses petits aient survécu ou non. */
    public Mount delivered() {
        return with(breeding.onceMore());
    }

    public Mount castrated() {
        return with(breeding.castrate());
    }

    /** Où en est sa gestation ; vide si elle n'est pas pleine. */
    public Optional<Pregnancy.Stage> pregnancyAt(Instant now) {
        return breeding.pregnancy().map(pregnancy -> pregnancy.stageAt(now, model.gestation()));
    }

    /** Sa gestation arrive aussitôt à terme (maître du jeu). */
    public Mount readyToDeliver(Instant now) {
        return breeding.pregnancy()
                .map(pregnancy -> with(breeding.expecting(new Pregnancy(now.minus(model.gestation()),
                        pregnancy.father()))))
                .orElse(this);
    }

    public Mount with(Breeding newBreeding) {
        return new Mount(id, owner, model, name, gender, level, experience, place, parkMapId, ridden, abilities,
                parkCellId, gauges, newBreeding);
    }

    /** Nourrie : elle regagne de l'énergie (le double pour une infatigable), sans dépasser son maximum. */
    public Mount fed(int energy) {
        return with(gauges.withEnergy(Math.min(maxEnergy(), gauges.energy() + mealEnergy(energy))));
    }

    /** Énergie qu'elle tire d'un aliment qui en donne normalement autant. */
    int mealEnergy(int energy) {
        return has(MountAbility.TIRELESS) ? 2 * energy : energy;
    }

    /** Son cavalier change de carte : elle y laisse un point d'énergie. */
    public Mount afterOneMap() {
        return with(gauges.withEnergy(gauges.energy() - 1));
    }

    /** En liberté dans cet enclos, sur cette cellule. */
    public Mount parkedIn(int mapId, int cellId, CharacterId keeper) {
        return new Mount(id, keeper, model, name, gender, level, experience, MountPlace.PARK, OptionalInt.of(mapId),
                false, abilities, OptionalInt.of(cellId), gauges, breeding);
    }

    /** Équipée par ce personnage, qui ne la chevauche pas encore. */
    public Mount equippedBy(CharacterId rider) {
        return new Mount(id, rider, model, name, gender, level, experience, MountPlace.EQUIPPED, OptionalInt.empty(),
                false, abilities, OptionalInt.empty(), gauges, breeding);
    }

    /** Laissée à l'étable de cet enclos par ce personnage. */
    public Mount stabledIn(int mapId, CharacterId keeper) {
        return new Mount(id, keeper, model, name, gender, level, experience, MountPlace.STABLE, OptionalInt.of(mapId),
                false, abilities, OptionalInt.empty(), gauges, breeding);
    }

    public Mount certified() {
        return new Mount(id, owner, model, name, gender, level, experience, MountPlace.CERTIFICATE,
                OptionalInt.empty(), false, abilities, OptionalInt.empty(), gauges, breeding);
    }

    public Mount riding(boolean newRidden) {
        return new Mount(id, owner, model, name, gender, level, experience, place, parkMapId, newRidden,
                abilities, parkCellId, gauges, breeding);
    }

    public Mount named(String newName) {
        return new Mount(id, owner, model, cleanName(newName), gender, level, experience, place, parkMapId, ridden,
                abilities, parkCellId, gauges, breeding);
    }

    /** Gagne de l'expérience (le double pour une sage) et monte les niveaux atteints, jusqu'au niveau maximal. */
    public Mount gainingExperience(long gained, ExperienceTable table) {
        if (gained <= 0) {
            return this;
        }
        long total = experience + (has(MountAbility.WISE) ? 2 * gained : gained);
        int reached = level;
        while (reached < MAX_LEVEL && reached < table.size() && table.floorOf(new Level(reached + 1)) <= total) {
            reached++;
        }
        return new Mount(id, owner, model, name, gender, reached, total, place, parkMapId, ridden, abilities,
                parkCellId, gauges, breeding);
    }

    /** Placée directement à ce niveau, au début de son expérience (maître du jeu). */
    public Mount atLevel(int newLevel, ExperienceTable table) {
        return new Mount(id, owner, model, name, gender, newLevel, table.floorOf(new Level(newLevel)), place,
                parkMapId, ridden, abilities, parkCellId, gauges, breeding);
    }

    public boolean has(MountAbility ability) {
        return abilities.contains(ability);
    }

    /** Avec cette capacité, ou sans. */
    public Mount withAbility(MountAbility ability, boolean owned) {
        Set<MountAbility> changed = EnumSet.noneOf(MountAbility.class);
        changed.addAll(abilities);
        if (owned) {
            changed.add(ability);
        } else {
            changed.remove(ability);
        }
        return withAbilities(changed);
    }

    public Mount withAbilities(Set<MountAbility> newAbilities) {
        return new Mount(id, owner, model, name, gender, level, experience, place, parkMapId, ridden, newAbilities,
                parkCellId, gauges, breeding);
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
