package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.FightPlacement;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

/** Les combats contre des monstres : ceux de la carte, et ceux que lance un habitant ou un objet. */
final class MonsterEngagements {

    /** Acteur du groupe qu'un PNJ lance contre un joueur, hors des numéros des habitants de la carte. */
    private static final int SUMMONED_GROUP_ACTOR_ID = -100_000;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final MonsterRepository monsters;
    private final FighterFactory fighterFactory;
    private final Sentries sentries;
    private final MonsterAggressions aggressions;
    private final RunningFights fights;
    private final FightOpenings openings;
    private final FightFlags flags;
    private final FightSpectators spectators;
    private final Duels duels;
    /** Ce joueur peut attaquer cette espèce de monstre. */
    private volatile BiPredicate<CharacterId, Integer> mayAttack = (characterId, monsterId) -> true;
    private volatile BiConsumer<CharacterId, Integer> shielded = (character, monster) -> {
    };

    /** Le combat que lance ce groupe, s'il n'est pas celui de ses seuls monstres. */
    private volatile BiFunction<Integer, MonsterGroup, Optional<ArrangedFight>> arrangements = (mapId, group) -> Optional.empty();

    MonsterEngagements(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                       MonsterRepository monsters, FighterFactory fighterFactory, Sentries sentries,
                       MonsterAggressions aggressions, RunningFights fights, FightOpenings openings, FightFlags flags,
                       FightSpectators spectators, Duels duels) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.fighterFactory = Objects.requireNonNull(fighterFactory, "fighterFactory");
        this.sentries = Objects.requireNonNull(sentries, "sentries");
        this.aggressions = Objects.requireNonNull(aggressions, "aggressions");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.openings = Objects.requireNonNull(openings, "openings");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
        this.duels = Objects.requireNonNull(duels, "duels");
    }

    /** Un joueur n'attaque que les monstres que lui laissent tous ces choix. */
    void shieldMonstersWith(BiPredicate<CharacterId, Integer> allowed) {
        mayAttack = mayAttack.and(Objects.requireNonNull(allowed, "allowed"));
    }

    void arrangeWith(BiFunction<Integer, MonsterGroup, Optional<ArrangedFight>> fights) {
        arrangements = Objects.requireNonNull(fights, "fights");
    }

    /** Un joueur a rejoint un monstre qu'il ne peut pas attaquer. */
    void onShielded(BiConsumer<CharacterId, Integer> listener) {
        shielded = Objects.requireNonNull(listener, "listener");
    }

    boolean engageMonsters(CharacterId characterId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().fighting() || found.get().movement().isPresent()
                || !found.get().character().energy().isAlive() || fights.engaged(characterId)) {
            return false;
        }
        OnlinePlayer player = found.get();
        Optional<GameMap> map = maps.findById(player.mapId());
        if (map.isEmpty()) {
            return false;
        }
        MapLayout layout = MapLayout.of(map.get());
        if (sentries.sentryOf(player, layout, player.cellId())
                .filter(sentry -> duels.aggress(sentry, characterId)).isPresent()) {
            return true;
        }
        Optional<MonsterGroup> target = populations.ifPopulated(player.mapId()).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.members().stream()
                        .allMatch(member -> mayAttack.test(characterId, member.monster().id())))
                .filter(group -> group.cellId() == player.cellId()
                        || layout.areNeighbours(group.cellId(), player.cellId()))
                // Celui qu'il a rejoint, avant un autre qui se tient juste à côté.
                .min(Comparator.comparing(group -> group.cellId() != player.cellId()))
                .or(() -> aggressions.attackerOf(player, layout, player.cellId()));
        Optional<ArrangedFight> arranged = target.flatMap(wanted -> arrangements.apply(player.mapId(), wanted));
        if (arranged.isPresent()) {
            return fightMonsters(characterId, arranged.get(), true);
        }
        Optional<MonsterGroup> group = target.flatMap(wanted -> populations.takeGroup(player.mapId(),
                wanted.actorId()));
        if (group.isEmpty()) {
            tellShielded(player);
            return false;
        }
        Optional<FightPlaces> places = placesFor(map.get(), layout, player.cellId(), group.get());
        if (places.isEmpty()) {
            populations.returnGroup(map.get(), group.get());
            return false;
        }
        start(player, map.get(), group.get(), places.get(), group, Optional.empty());
        return true;
    }

    private void tellShielded(OnlinePlayer player) {
        populations.ifPopulated(player.mapId()).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.cellId() == player.cellId())
                .flatMap(group -> group.members().stream()).map(member -> member.monster().id())
                .filter(monster -> !mayAttack.test(player.character().id(), monster)).findFirst()
                .ifPresent(monster -> shielded.accept(player.character().id(), monster));
    }

    boolean fightMonsters(CharacterId characterId, ArrangedFight arranged) {
        return fightMonsters(characterId, arranged, false);
    }

    private boolean fightMonsters(CharacterId characterId, ArrangedFight arranged, boolean onMap) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(openings::free);
        List<MonsterGroup.Member> members = player.map(found -> members(arranged.monsters(), found.character().level().value()))
                .orElse(List.of());
        List<MonsterGroup.Member> allies = player.map(found -> members(arranged.allies(), found.character().level().value()))
                .orElse(List.of());
        Optional<GameMap> map = player.flatMap(found -> maps.findById(found.mapId()));
        if (members.isEmpty() || map.isEmpty() || allies.size() < arranged.allies().size()) {
            return false;
        }
        MapLayout layout = MapLayout.of(map.get());
        // Ce groupe n'est pas posé sur la carte : il n'y revient ni après une défaite, ni après une victoire.
        MonsterGroup group = new MonsterGroup(SUMMONED_GROUP_ACTOR_ID, player.get().cellId(), Orientation.DEFAULT,
                members, true);
        Optional<FightPlaces> places = arranged.scene().flatMap(ArrangedFight.Scene::places)
                .or(() -> placesFor(map.get(), layout, player.get().cellId(), group))
                .filter(chosen -> chosen.challengers().size() > allies.size());
        places.ifPresent(chosen -> start(player.get(), map.get(), group, chosen, Optional.empty(),
                Optional.of(new Arrangement(arranged, allies, onMap))));
        return places.isPresent();
    }

    /** @param onMap ces monstres attendaient là qu'on les attaque */
    private record Arrangement(ArrangedFight fight, List<MonsterGroup.Member> allies, boolean onMap) {
    }

    /** @return vide si l'un des monstres, ou son grade, n'existe pas */
    private List<MonsterGroup.Member> members(List<SummonedMonster> summoned, int playerLevel) {
        Map<Integer, MonsterTemplate> known = monsters.findMonsters(summoned.stream()
                .map(SummonedMonster::monsterId).distinct().toList());
        boolean allExist = summoned.stream().allMatch(wanted -> known.containsKey(wanted.monsterId())
                && wanted.grade() <= known.get(wanted.monsterId()).levels().size());
        if (!allExist) {
            return List.of();
        }
        return summoned.stream()
                .map(wanted -> {
                    MonsterTemplate monster = known.get(wanted.monsterId());
                    return new MonsterGroup.Member(monster,
                            monster.levels().get(wanted.gradeFor(playerLevel, monster.levels()) - 1));
                })
                .toList();
    }

    /** Celles de la base si chacun y trouve sa place, sinon des cellules autour du joueur et du groupe. */
    private Optional<FightPlaces> placesFor(GameMap map, MapLayout layout, int playerCell, MonsterGroup group) {
        int monsters = group.members().size();
        return maps.findFightPlaces(map.id()).map(stored -> stored.standableOn(layout))
                .filter(stored -> stored.fits(1, monsters))
                .or(() -> Optional.of(FightPlacement.around(layout, playerCell, group.cellId(),
                        Math.max(FightOpenings.GENERATED_PLACES_PER_TEAM, monsters))))
                .filter(chosen -> chosen.fits(1, monsters));
    }

    /**
     * @param onMap le groupe s'il était posé sur la carte, où il reviendra ; vide pour un monstre lancé par un PNJ
     * @param arrangement ce que l'habitant qui le lance a prévu de plus
     */
    private void start(OnlinePlayer player, GameMap map, MonsterGroup group, FightPlaces places,
                       Optional<MonsterGroup> onMap, Optional<Arrangement> arrangement) {
        List<MonsterGroup.Member> allies = arrangement.map(Arrangement::allies).orElse(List.of());
        Optional<ArrangedFight.Scene> scene = arrangement.flatMap(found -> found.fight().scene());
        List<Integer> challengerCells = openings.shuffled(places.challengers());
        List<Integer> defenderCells = openings.shuffled(places.defenders());
        List<Fighter> fighters = new ArrayList<>();
        fighters.add(scene.map(found -> fighterFactory.actorFighter(player, challengerCells.getFirst(), found.role()))
                .orElseGet(() -> fighterFactory.playerFighter(player, challengerCells.getFirst())));
        for (int i = 0; i < group.members().size(); i++) {
            fighters.add(fighterFactory.monsterFighter(-(i + 1), group.members().get(i), defenderCells.get(i)));
        }
        for (int i = 0; i < allies.size(); i++) {
            fighters.add(fighterFactory.monsterFighter(-(group.members().size() + i + 1), allies.get(i),
                    challengerCells.get(i + 1)).inTeam(FightTeam.CHALLENGERS));
        }
        RunningFight running = openings.open(map, FightType.PVM, places, fighters, player.character().id(), onMap);
        scene.ifPresent(found -> running.leadsBackTo(found.back()));
        if (arrangement.filter(Arrangement::onMap).isPresent()) {
            running.againstChampions();
        }
        if (arrangement.filter(found -> !found.fight().rewarded()).isPresent()) {
            running.withoutReward();
        }
        onMap.ifPresent(found -> running.starBonus(populations.starBonus(found)));
        synchronized (running) {
            openings.enlist(running, player);
            onMap.ifPresent(found -> {
                GameNotification groupGone = new MapNotification.InhabitantRemoved(found.actorId());
                presence.playersOn(map.id()).forEach(other -> other.connection().notify(groupGone));
            });
            player.connection().notify(new FightNotification.FightJoined(FightTeam.CHALLENGERS, places,
                    (int) FightService.PLACEMENT_TIME.toMillis(), FightType.PVM));
            player.connection().notify(new FightNotification.FightersShown(running.fight().fighters()));
            RoleSpells.show(fighters.getFirst(), player);
            spectators.showFightCount(map.id());
            running.plantFlags(player.cellId(), group.actorId(), group.cellId());
            fights.notifyMap(running, flags.flagsOf(running));
        }
        openings.awaitPlacement(running);
    }
}
