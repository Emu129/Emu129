package fr.emu129.application.service.game;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Level;

/** Les règles du jeu que les modules de gameplay changent. Sans module, celles de la 1.29. */
public final class ExtensionRules {

    private volatile int podsPerLevel;
    private volatile int monsterFightTeam = Integer.MAX_VALUE;
    private volatile boolean flatCosts;
    private final Set<Integer> dutyFreeMaps = ConcurrentHashMap.newKeySet();

    /** Des pods en plus pour chaque niveau du personnage. */
    public void addPodsPerLevel(int pods) {
        if (pods < 0) {
            throw new IllegalArgumentException("Negative pods per level: " + pods);
        }
        podsPerLevel += pods;
    }

    /** Pas plus de tant de joueurs dans un combat contre des monstres. */
    public void limitMonsterFightTeams(int players) {
        if (players < 1) {
            throw new IllegalArgumentException("A team needs at least one player: " + players);
        }
        monsterFightTeam = Math.min(monsterFightTeam, players);
    }

    /** Une caractéristique garde son premier prix, si haut qu'elle monte. */
    public void removeCharacteristicTiers() {
        flatCosts = true;
    }

    /** Cette carte du Duty Free reste ouverte, même si le serveur le ferme. */
    public void openDutyFreeMap(int mapId) {
        dutyFreeMaps.add(mapId);
    }

    public boolean opensDutyFreeMap(int mapId) {
        return dutyFreeMaps.contains(mapId);
    }

    public int podsAt(Level level) {
        return podsPerLevel * level.value();
    }

    public int monsterFightTeam() {
        return monsterFightTeam;
    }

    /** Les classes de cette base, avec les prix de caractéristiques des modules. */
    public BreedRepository over(BreedRepository world) {
        Objects.requireNonNull(world, "world");
        return breed -> {
            BreedProgression own = world.progressionOf(breed);
            return flatCosts ? new BreedProgression(own.spells(), own.costs().withoutTiers(), own.automaticRanks()) : own;
        };
    }
}
