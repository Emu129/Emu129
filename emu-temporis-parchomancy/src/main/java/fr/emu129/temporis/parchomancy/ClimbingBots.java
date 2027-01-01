package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.plugin.api.PluginPlayers;

/** La Tour des défis vue des bots : ses combats, et rien des collectes, des énigmes ni des clés, laissées aux joueurs. */
final class ClimbingBots implements BotTower {

    /** Symmetron se gagne en se plaçant selon ses barrières : un monstre ne saurait pas le faire. */
    private static final int SYMMETRON = 7;

    private final List<TowerFloor> floors;
    private final PluginPlayers players;
    private final TowerDoors doors;

    ClimbingBots(List<TowerFloor> floors, PluginPlayers players, TowerDoors doors) {
        this.floors = floors.stream().filter(floor -> floor.isFight() && floor.number() != SYMMETRON).toList();
        this.players = Objects.requireNonNull(players, "players");
        this.doors = Objects.requireNonNull(doors, "doors");
    }

    @Override
    public String name() {
        return "Tour des défis";
    }

    @Override
    public boolean holds(int mapId) {
        return ChallengeTower.ROOMS.contains(mapId) || floors.stream().anyMatch(floor -> floor.room().mapId() == mapId);
    }

    @Override
    public List<Floor> openFloors() {
        return floors.stream().filter(floor -> doors.isOpen(floor.number())).map(floor -> new Floor(floor.number(),
                floor.room().entrance(), ((FloorTrial.Fight) floor.trial()).fight(floor.number()))).toList();
    }

    @Override
    public Set<Integer> beatenBy(CharacterId bot) {
        Set<Integer> finished = players.finishedQuests(bot);
        return floors.stream().filter(floor -> finished.contains(floor.id())).map(TowerFloor::number)
                .collect(Collectors.toSet());
    }

    @Override
    public void begin(CharacterId bot, int floor) {
        players.startQuest(bot, TowerFloor.idOf(floor));
    }
}
