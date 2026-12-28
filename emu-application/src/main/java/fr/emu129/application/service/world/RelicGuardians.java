package fr.emu129.application.service.world;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.GameMap;

/**
 * Le Mominotor et le Déminoboule, qui portent les reliques du Minotoror. Chacun est unique : il se tient dans l'une des
 * salles qui entourent le centre du labyrinthe et, vaincu, reparaît dix minutes plus tard dans l'une d'elles.
 */
public final class RelicGuardians {

    static final int MOMINOTOR = 831;
    static final int DEMINOBOULE = 832;
    /** Les salles autour du centre, sauf le cimetière, où aucun monstre ne vit. */
    static final List<Integer> ROOMS = List.of(9575, 9576, 9577, 9556, 9561, 9562, 9563);
    static final Duration RETURN_TIME = Duration.ofMinutes(10);

    private final MapPopulations populations;
    private final MapRepository maps;
    private final PresenceRegistry presence;
    private final FightScheduler scheduler;
    private final RandomGenerator random;
    private final Map<Integer, Integer> roomByGuardian = new HashMap<>();

    public RelicGuardians(MapPopulations populations, MapRepository maps, PresenceRegistry presence,
                          FightScheduler scheduler, RandomGenerator random) {
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Place les deux gardiens dans deux salles différentes. */
    public void release() {
        place(MOMINOTOR);
        place(DEMINOBOULE);
    }

    /** Un joueur a vaincu ces monstres ; un gardien battu dans la salle du Minotoror n'est pas celui du labyrinthe. */
    public void defeated(CharacterId winner, Map<Integer, Integer> species) {
        List.of(MOMINOTOR, DEMINOBOULE).stream().filter(species::containsKey).filter(this::leftItsRoom)
                .forEach(guardian -> scheduler.schedule(RETURN_TIME, () -> place(guardian)));
    }

    /** Vrai une seule fois par défaite, quel que soit le nombre de vainqueurs. */
    private synchronized boolean leftItsRoom(int guardian) {
        Integer room = roomByGuardian.get(guardian);
        boolean still = room == null || populations.ifPopulated(room).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .anyMatch(group -> group.members().stream().anyMatch(member -> member.monster().id() == guardian));
        if (!still) {
            roomByGuardian.remove(guardian);
        }
        return !still;
    }

    private synchronized void place(int guardian) {
        List<Integer> rooms = new ArrayList<>(ROOMS);
        rooms.removeAll(roomByGuardian.values());
        int room = rooms.get(random.nextInt(rooms.size()));
        maps.findById(room).ifPresent(map -> populations.addGroupLedBy(map, guardian, random).ifPresent(group -> {
            roomByGuardian.put(guardian, room);
            show(map, group);
        }));
    }

    private void show(GameMap map, MonsterGroup group) {
        GameNotification appeared = new MapNotification.InhabitantsAppeared(List.of(), List.of(group));
        presence.playersOn(map.id()).forEach(player -> player.connection().notify(appeared));
    }
}
