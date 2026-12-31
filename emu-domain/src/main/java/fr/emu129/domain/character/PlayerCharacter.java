package fr.emu129.domain.character;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.world.MapPosition;

/**
 * Un personnage existant (nommé ainsi pour ne pas masquer java.lang.Character).
 *
 * @param baseCharacteristics ce que lui ont rapporté ses points de caractéristiques
 * @param lifeLost            points de vie qui lui manquent pour être en pleine santé : sa vie suit ainsi
 *                            sa vie maximale quand elle change (équipement, vitalité, niveau)
 * @param energy              énergie qui lui reste, et s'il est vivant
 * @param allegiance          son camp, son honneur et ses ailes
 */
public record PlayerCharacter(
        CharacterId id,
        AccountId accountId,
        CharacterName name,
        Breed breed,
        Gender gender,
        Level level,
        Progress progress,
        Colors colors,
        Kamas kamas,
        MapPosition position,
        BaseCharacteristics baseCharacteristics,
        int lifeLost,
        Energy energy,
        Allegiance allegiance) {

    public PlayerCharacter {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(breed, "breed");
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(colors, "colors");
        Objects.requireNonNull(kamas, "kamas");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(baseCharacteristics, "baseCharacteristics");
        Objects.requireNonNull(energy, "energy");
        Objects.requireNonNull(allegiance, "allegiance");
        if (lifeLost < 0) {
            throw new IllegalArgumentException("Negative life lost: " + lifeLost);
        }
    }

    /** Neutre. */
    public PlayerCharacter(CharacterId id, AccountId accountId, CharacterName name, Breed breed, Gender gender,
                           Level level, Progress progress, Colors colors, Kamas kamas, MapPosition position,
                           BaseCharacteristics baseCharacteristics, int lifeLost, Energy energy) {
        this(id, accountId, name, breed, gender, level, progress, colors, kamas, position, baseCharacteristics,
                lifeLost, energy, Allegiance.NEUTRAL);
    }

    /** En pleine santé. */
    public PlayerCharacter(CharacterId id, AccountId accountId, CharacterName name, Breed breed, Gender gender,
                           Level level, Progress progress, Colors colors, Kamas kamas, MapPosition position,
                           BaseCharacteristics baseCharacteristics) {
        this(id, accountId, name, breed, gender, level, progress, colors, kamas, position, baseCharacteristics, 0,
                Energy.FULL);
    }

    /** Sans aucun point investi, en pleine santé. */
    public PlayerCharacter(CharacterId id, AccountId accountId, CharacterName name, Breed breed, Gender gender,
                           Level level, Progress progress, Colors colors, Kamas kamas, MapPosition position) {
        this(id, accountId, name, breed, gender, level, progress, colors, kamas, position, BaseCharacteristics.NONE);
    }

    public PlayerCharacter movedTo(MapPosition newPosition) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, newPosition,
                baseCharacteristics, lifeLost, energy, allegiance);
    }

    /** Le même personnage sous un autre nom (renommé par un maître du jeu). */
    public PlayerCharacter renamed(CharacterName newName) {
        return new PlayerCharacter(id, accountId, newName, breed, gender, level, progress, colors, kamas, position,
                baseCharacteristics, lifeLost, energy, allegiance);
    }

    public PlayerCharacter redrawn(Gender newGender, Colors newColors) {
        return new PlayerCharacter(id, accountId, name, breed, newGender, level, progress, newColors, kamas, position,
                baseCharacteristics, lifeLost, energy, allegiance);
    }

    /**
     * Le même personnage dans une autre classe : il récupère tous les points de son niveau et garde les points de ses
     * parchemins (ses sorts changent à part).
     */
    public PlayerCharacter ofBreed(Breed newBreed, LevelGains gains) {
        return new PlayerCharacter(id, accountId, name, newBreed, gender, level, progress, colors, kamas, position,
                baseCharacteristics, lifeLost, energy, allegiance)
                .withCharacteristicsReset(gains).withSpellPointsReset(gains);
    }

    public PlayerCharacter withKamas(Kamas newKamas) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, newKamas, position,
                baseCharacteristics, lifeLost, energy, allegiance);
    }

    /**
     * Investit des points dans une caractéristique, au prix du palier où elle se trouve.
     *
     * @return vide s'il n'a pas assez de points
     */
    public Optional<PlayerCharacter> boost(Characteristic characteristic, BoostCosts costs) {
        BoostCosts.Tier tier = costs.tierFor(characteristic, baseCharacteristics.get(characteristic));
        if (progress.characteristicPoints() < tier.cost()) {
            return Optional.empty();
        }
        return Optional.of(new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.spendingCharacteristicPoints(tier.cost()), colors, kamas, position,
                baseCharacteristics.plus(characteristic, tier.gain()), lifeLost, energy, allegiance));
    }

    /**
     * Monte d'un coup une caractéristique jusqu'à ce nombre de crans, en changeant de palier au passage. Il s'arrête
     * dès que ses points ne suffisent plus pour le cran suivant.
     *
     * @return vide s'il n'y a pas de quoi monter d'un seul cran
     */
    public Optional<PlayerCharacter> boost(Characteristic characteristic, BoostCosts costs, int times) {
        int budget = progress.characteristicPoints();
        int spent = 0;
        int gained = 0;
        int base = baseCharacteristics.get(characteristic);
        BoostCosts.Tier tier = costs.tierFor(characteristic, base);
        for (int step = 0; step < times && tier.cost() <= budget - spent; step++) {
            spent += tier.cost();
            gained += tier.gain();
            tier = costs.tierFor(characteristic, base + gained);
        }
        if (gained == 0) {
            return Optional.empty();
        }
        return Optional.of(new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.spendingCharacteristicPoints(spent), colors, kamas, position,
                baseCharacteristics.plus(characteristic, gained), lifeLost, energy, allegiance));
    }

    /** Gagne de l'expérience, sans changer de niveau : la montée se fait à part. */
    public PlayerCharacter gainingExperience(long gained) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress.gainingExperience(gained),
                colors, kamas, position, baseCharacteristics, lifeLost, energy, allegiance);
    }

    /** Dépense des points de sorts (montée d'un sort). */
    public PlayerCharacter spendingSpellPoints(int points) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress.spendingSpellPoints(points),
                colors, kamas, position, baseCharacteristics, lifeLost, energy, allegiance);
    }

    /** Points de caractéristiques et de sorts en plus (ou en moins), donnés par un maître du jeu. */
    public PlayerCharacter gainingPoints(int characteristic, int spell) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.gainingPoints(characteristic, spell), colors, kamas, position, baseCharacteristics,
                lifeLost, energy, allegiance);
    }

    /** Points de base en plus dans une caractéristique, gagnés par parchemin : il ne dépense aucun point. */
    public PlayerCharacter gainingCharacteristic(Characteristic characteristic, int points) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, position,
                baseCharacteristics.plusScrolled(characteristic, points), lifeLost, energy, allegiance);
    }

    /**
     * Caractéristiques remises à zéro : il récupère tous les points de caractéristiques de son niveau. Il garde les
     * points de ses parchemins, qu'il n'a pas payés en points. Comme sa vie maximale change, il retrouve toute sa vie.
     */
    public PlayerCharacter withCharacteristicsReset(LevelGains gains) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.resettingCharacteristicPoints(level, gains), colors, kamas, position,
                baseCharacteristics.onlyScrolled(), 0, energy, allegiance);
    }

    /** Caractéristiques vraiment remises à zéro : les points de ses parchemins sont perdus aussi. */
    public PlayerCharacter withCharacteristicsForgotten(LevelGains gains) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.resettingCharacteristicPoints(level, gains), colors, kamas, position,
                BaseCharacteristics.NONE, 0, energy, allegiance);
    }

    /** Caractéristiques ramenées à cette valeur : il récupère les points qu'il avait investis au-dessus. */
    public PlayerCharacter withCharacteristicsCappedAt(int highest, BoostCosts costs) {
        int refund = Arrays.stream(Characteristic.values()).mapToInt(characteristic ->
                costs.between(characteristic, highest, baseCharacteristics.get(characteristic))).sum();
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress.gainingPoints(refund, 0), colors,
                kamas, position, baseCharacteristics.cappedAt(highest), 0, energy, allegiance);
    }

    /** Points de sorts remis à zéro : il récupère tous ceux de son niveau (ses sorts sont remis au niveau 1 à part). */
    public PlayerCharacter withSpellPointsReset(LevelGains gains) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level,
                progress.resettingSpellPoints(level, gains), colors, kamas, position, baseCharacteristics,
                lifeLost, energy, allegiance);
    }

    /** Le même personnage, à qui il manque ce nombre de points de vie. */
    public PlayerCharacter withLifeLost(int newLifeLost) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, position,
                baseCharacteristics, newLifeLost, energy, allegiance);
    }

    /** Le même personnage, avec cette énergie. */
    public PlayerCharacter withEnergy(Energy newEnergy) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, position,
                baseCharacteristics, lifeLost, newEnergy, allegiance);
    }

    /** Le même personnage, lié ainsi à son camp. */
    public PlayerCharacter withAllegiance(Allegiance newAllegiance) {
        return new PlayerCharacter(id, accountId, name, breed, gender, level, progress, colors, kamas, position,
                baseCharacteristics, lifeLost, energy, newAllegiance);
    }

    /**
     * Place le personnage à un autre niveau, au début de son expérience. En montant, il gagne les points de
     * chaque niveau ; en descendant, ses caractéristiques sont remises à zéro (sauf les points de ses parchemins),
     * il récupère tous les points de son nouveau niveau et retrouve toute sa vie.
     */
    public PlayerCharacter atLevel(Level newLevel, ExperienceTable experienceTable, LevelGains gains) {
        Objects.requireNonNull(newLevel, "newLevel");
        if (newLevel.value() >= level.value()) {
            return new PlayerCharacter(id, accountId, name, breed, gender, newLevel,
                    progress.gainingLevels(newLevel.value() - level.value(), experienceTable.floorOf(newLevel), gains),
                    colors, kamas, position, baseCharacteristics, lifeLost, energy, allegiance);
        }
        return new PlayerCharacter(id, accountId, name, breed, gender, newLevel,
                Progress.startingAt(newLevel, experienceTable, gains), colors, kamas, position,
                baseCharacteristics.onlyScrolled(), 0, energy, allegiance);
    }

    public int skin() {
        return breed.skinFor(gender);
    }

    public boolean belongsTo(AccountId account) {
        return accountId.equals(account);
    }

    public boolean requiresSecretAnswerForDeletion() {
        return level.value() >= CharacterRules.SECRET_ANSWER_LEVEL;
    }
}
