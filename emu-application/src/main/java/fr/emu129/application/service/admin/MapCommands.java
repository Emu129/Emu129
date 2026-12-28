package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPopulation;
import fr.emu129.domain.world.Orientation;

/**
 * Commandes de la console qui modifient les habitants de la carte où se trouve le maître du jeu. Tout se
 * désigne par numéro. Les PNJ et les règles d'apparition sont enregistrés dans la base monde ; les groupes posés
 * par MOBSPAWN ne vivent qu'en mémoire.
 */
public final class MapCommands implements ConsoleCommands {

    /** Un groupe de Dofus compte au plus huit monstres. */
    static final int MAX_GROUP_SIZE = 8;
    static final int MAX_GROUP_COUNT = 20;
    static final int DEFAULT_GROUP_COUNT = 3;
    static final int DEFAULT_MAX_GROUP_SIZE = 4;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final NpcRepository npcs;
    private final MonsterRepository monsters;
    private final RandomGenerator random;

    public MapCommands(PresenceRegistry presence, MapRepository maps, MapPopulations populations, NpcRepository npcs,
                       MonsterRepository monsters, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("MOBSPAWN", "MOBSPAWN <monstre>[:niveau] …",
                        "poser sur ta cellule un groupe temporaire (jamais réapparu), ex. MOBSPAWN 31 31:4 34",
                        this::spawnGroup, "SPAWNMOB"),
                ConsoleCommand.of("MOBRELOAD", "MOBRELOAD", "replacer les monstres et PNJ de la carte d'après la base",
                        this::reload, "RELOADMOBS"),
                ConsoleCommand.of("MOBRULES", "MOBRULES [groupes taille]",
                        "voir ou changer le nombre de groupes et leur taille maximale sur la carte", this::rules,
                        "MOBPROPS"),
                ConsoleCommand.of("MOBPOOL", "MOBPOOL [ADD|DEL <monstre> [niveau]]",
                        "voir, ajouter ou retirer les monstres possibles sur la carte", this::pool),
                ConsoleCommand.of("NPCADD", "NPCADD <pnj> [orientation]", "poser un PNJ sur ta cellule (enregistré)",
                        this::addNpc, "ADDNPC"),
                ConsoleCommand.of("NPCDEL", "NPCDEL [cellule]", "retirer le PNJ sur ou à côté de toi (enregistré)",
                        this::removeNpc, "DELNPC"));
    }

    /** MOBSPAWN &lt;monstre&gt;[:niveau] … : groupe temporaire sur la cellule du maître du jeu. */
    ConsoleReply spawnGroup(OnlinePlayer admin, List<String> arguments) {
        List<MonsterGroup.Member> members;
        try {
            members = membersOf("MOBSPAWN", arguments);
        } catch (IllegalArgumentException refused) {
            return error(refused.getMessage());
        }
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        populations.of(map.get());
        MonsterGroup group = populations.addMonsterGroup(map.get(), admin.cellId(), Orientation.DEFAULT, members, true);
        tellMap(admin.mapId(), new MapNotification.InhabitantsAppeared(List.of(), List.of(group)));
        return ConsoleReply.of(ConsoleLine.success("Groupe temporaire posé cellule " + admin.cellId() + " : "
                + describe(members) + ". Il disparaît au prochain MOBRELOAD ou redémarrage."));
    }

    /** SOULSTONE &lt;monstre&gt;[:niveau] … : une pierre d'âme pleine, comme si ce groupe venait d'être capturé. */
    ConsoleReply giveSoulStone(OnlinePlayer admin, List<String> arguments, SoulArena souls) {
        List<MonsterGroup.Member> members;
        try {
            members = membersOf("SOULSTONE", arguments);
        } catch (IllegalArgumentException refused) {
            return error(refused.getMessage());
        }
        souls.giveStone(admin.character().id(), members.stream()
                .map(member -> new SoulStone.Soul(member.monster().id(), member.level())).toList());
        return ConsoleReply.of(ConsoleLine.success("Pierre d'âme reçue : " + describe(members) + "."));
    }

    private static String describe(List<MonsterGroup.Member> members) {
        return members.stream().map(member -> member.monster().name() + " (" + member.monster().id() + ") niv. "
                + member.level()).collect(Collectors.joining(", "));
    }

    /** @throws IllegalArgumentException si ces arguments ne décrivent pas un groupe, avec ce qu'il faut en dire */
    private List<MonsterGroup.Member> membersOf(String command, List<String> arguments) {
        String usage = "Usage : " + command + " <monstre>[:niveau] … (1 à " + MAX_GROUP_SIZE + " monstres), ex. "
                + command + " 31 31:4 34";
        if (arguments.isEmpty() || arguments.size() > MAX_GROUP_SIZE) {
            throw new IllegalArgumentException(usage);
        }
        List<int[]> wanted = new ArrayList<>();
        for (String argument : arguments) {
            String[] parts = argument.split(":", -1);
            Optional<Integer> monsterId = number(parts[0]);
            Optional<Integer> level = parts.length == 2 ? number(parts[1]) : Optional.of(-1);
            if (parts.length > 2 || monsterId.isEmpty() || level.isEmpty()) {
                throw new IllegalArgumentException(usage);
            }
            wanted.add(new int[] {monsterId.get(), level.get()});
        }
        Map<Integer, MonsterTemplate> templates = monsters.findMonsters(
                wanted.stream().map(entry -> entry[0]).collect(Collectors.toSet()));
        List<MonsterGroup.Member> members = new ArrayList<>();
        for (int[] entry : wanted) {
            MonsterTemplate monster = templates.get(entry[0]);
            if (monster == null || monster.levels().isEmpty()) {
                throw new IllegalArgumentException("Aucun monstre numéro " + entry[0] + ".");
            }
            if (entry[1] >= 0 && !monster.hasLevel(entry[1])) {
                throw new IllegalArgumentException(describe(monster) + " n'existe qu'aux niveaux " + levels(monster) + ".");
            }
            int level = entry[1] >= 0 ? entry[1] : monster.levels().get(random.nextInt(monster.levels().size()));
            members.add(new MonsterGroup.Member(monster, level));
        }
        return members;
    }

    /** NPCADD &lt;pnj&gt; [orientation] : PNJ enregistré sur la cellule du maître du jeu. */
    ConsoleReply addNpc(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> templateId = arguments.isEmpty() ? Optional.empty() : number(arguments.getFirst());
        Optional<Orientation> orientation = arguments.size() < 2 ? Optional.of(admin.orientation())
                : number(arguments.get(1)).flatMap(Orientation::fromId);
        if (templateId.isEmpty() || orientation.isEmpty() || arguments.size() > 2) {
            return error("Usage : NPCADD <pnj> [orientation 0 à 7]");
        }
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        NpcTemplate template = npcs.findTemplates(Set.of(templateId.get())).get(templateId.get());
        if (template == null) {
            return error("Aucun PNJ numéro " + templateId.get() + ".");
        }
        int cellId = admin.cellId();
        MapPopulation population = populations.of(map.get());
        boolean taken = population.npcs().stream().anyMatch(npc -> npc.cellId() == cellId)
                || npcs.findSpawnsOn(admin.mapId()).stream().anyMatch(spawn -> spawn.position().cellId() == cellId);
        if (taken) {
            return error("Un PNJ occupe déjà la cellule " + cellId + ". Retire-le d'abord avec NPCDEL.");
        }
        npcs.placeNpc(new NpcSpawn(template.id(), new MapPosition(admin.mapId(), cellId), orientation.get()));
        Npc npc = populations.addNpc(map.get(), template, cellId, orientation.get());
        tellMap(admin.mapId(), new MapNotification.InhabitantsAppeared(List.of(npc), List.of()));
        return ConsoleReply.of(ConsoleLine.success(template.name() + " (" + template.id() + ") posé cellule " + cellId
                + ", orientation " + orientation.get().id() + ". Enregistré dans la base monde."));
    }

    /** NPCDEL [cellule] : retire le PNJ de cette cellule, ou celui sur ou à côté du maître du jeu. */
    ConsoleReply removeNpc(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> cellId = arguments.size() == 1 ? number(arguments.getFirst()) : Optional.empty();
        if (arguments.size() > 1 || arguments.size() == 1 && cellId.isEmpty()) {
            return error("Usage : NPCDEL [cellule]");
        }
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        List<Npc> present = populations.of(map.get()).npcs();
        List<Npc> candidates;
        if (cellId.isPresent()) {
            candidates = present.stream().filter(npc -> npc.cellId() == cellId.get()).toList();
        } else {
            candidates = present.stream().filter(npc -> npc.cellId() == admin.cellId()).toList();
            if (candidates.isEmpty()) {
                MapLayout layout = MapLayout.of(map.get());
                candidates = present.stream().filter(npc -> layout.areNeighbours(npc.cellId(), admin.cellId())).toList();
            }
        }
        if (candidates.size() != 1) {
            String where = cellId.map(cell -> "sur la cellule " + cell).orElse("sur ta cellule ni à côté");
            String start = candidates.isEmpty() ? "Aucun PNJ " + where + "." : "Plusieurs PNJ à côté de toi.";
            List<Npc> listed = candidates.isEmpty() ? present : candidates;
            return error(start + (listed.isEmpty() ? " Cette carte n'en a aucun."
                    : " Précise la cellule (NPCDEL <cellule>) : " + listed.stream()
                            .map(npc -> npc.template().name() + " (" + npc.template().id() + ") cellule " + npc.cellId())
                            .collect(Collectors.joining(", ")) + "."));
        }
        Npc npc = candidates.getFirst();
        npcs.removeNpc(new MapPosition(admin.mapId(), npc.cellId()));
        populations.removeNpc(admin.mapId(), npc.actorId());
        tellMap(admin.mapId(), new MapNotification.InhabitantRemoved(npc.actorId()));
        return ConsoleReply.of(ConsoleLine.success(npc.template().name() + " (" + npc.template().id()
                + ") retiré de la cellule " + npc.cellId() + ". Enregistré dans la base monde."));
    }

    /** MOBRELOAD : replace les monstres (et les PNJ) de la carte d'après la base monde. */
    ConsoleReply reload(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty()) {
            return error("Usage : MOBRELOAD");
        }
        return maps.findById(admin.mapId())
                .map(map -> ConsoleReply.of(ConsoleLine.success(reload(map))))
                .orElseGet(() -> error("Ta carte est introuvable."));
    }

    /** MOBRULES [groupes taille] : nombre de groupes et taille maximale d'un groupe. */
    ConsoleReply rules(OnlinePlayer admin, List<String> arguments) {
        Optional<MapMonsterRules> current = monsters.findRules(admin.mapId());
        if (arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info(current
                    .map(found -> found.groupCount() + " groupe(s) à la fois, jusqu'à " + found.maxGroupSize()
                            + " monstre(s) par groupe ; " + distinctMonsters(found) + " monstre(s) possible(s), "
                            + "voir MOBPOOL.")
                    .orElse("Aucune règle d'apparition sur cette carte. MOBPOOL ADD <monstre> pour en créer une.")));
        }
        Optional<Integer> groupCount = number(arguments.getFirst());
        Optional<Integer> groupSize = arguments.size() == 2 ? number(arguments.get(1)) : Optional.empty();
        if (arguments.size() != 2 || groupCount.isEmpty() || groupSize.isEmpty()
                || groupCount.get() < 0 || groupCount.get() > MAX_GROUP_COUNT
                || groupSize.get() < 1 || groupSize.get() > MAX_GROUP_SIZE) {
            return error("Usage : MOBRULES <groupes 0 à " + MAX_GROUP_COUNT + "> <monstres par groupe 1 à "
                    + MAX_GROUP_SIZE + ">");
        }
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        MapMonsterRules updated = current.orElseGet(() -> new MapMonsterRules(admin.mapId(), List.of(), 0, 0))
                .withSettings(groupCount.get(), groupSize.get());
        monsters.replaceRules(updated);
        return ConsoleReply.of(ConsoleLine.success(groupCount.get() + " groupe(s) de " + groupSize.get()
                + " monstre(s) au plus, enregistré. " + reload(map.get())));
    }

    /** MOBPOOL [ADD|DEL &lt;monstre&gt; [niveau]] : monstres qui peuvent apparaître sur la carte. */
    ConsoleReply pool(OnlinePlayer admin, List<String> arguments) {
        Optional<MapMonsterRules> current = monsters.findRules(admin.mapId());
        if (arguments.isEmpty()) {
            return listPool(current);
        }
        String action = arguments.getFirst().toUpperCase(Locale.ROOT);
        Optional<Integer> monsterId = arguments.size() >= 2 ? number(arguments.get(1)) : Optional.empty();
        Optional<Integer> level = arguments.size() == 3 ? number(arguments.get(2)) : Optional.of(-1);
        if (!Set.of("ADD", "DEL").contains(action) || monsterId.isEmpty() || level.isEmpty() || arguments.size() > 3) {
            return error("Usage : MOBPOOL, MOBPOOL ADD <monstre> [niveau] ou MOBPOOL DEL <monstre> [niveau]");
        }
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        MonsterTemplate monster = monsters.findMonsters(Set.of(monsterId.get())).get(monsterId.get());
        if (monster == null || monster.levels().isEmpty()) {
            return error("Aucun monstre numéro " + monsterId.get() + ".");
        }
        if (level.get() >= 0 && !monster.hasLevel(level.get())) {
            return error(describe(monster) + " n'existe qu'aux niveaux " + levels(monster) + ".");
        }
        String created = current.isEmpty()
                ? " Règle créée : " + DEFAULT_GROUP_COUNT + " groupe(s) de " + DEFAULT_MAX_GROUP_SIZE
                        + " monstre(s) au plus (MOBRULES pour changer)."
                : "";
        MapMonsterRules rules = current.orElseGet(() -> new MapMonsterRules(admin.mapId(), List.of(),
                DEFAULT_GROUP_COUNT, DEFAULT_MAX_GROUP_SIZE));
        List<MonsterGrade> pool = new ArrayList<>(rules.pool());
        String done;
        if (action.equals("ADD")) {
            List<Integer> added = level.get() >= 0 ? List.of(level.get())
                    : List.copyOf(new LinkedHashSet<>(monster.levels()));
            added.forEach(each -> pool.add(new MonsterGrade(monster.id(), each)));
            done = describe(monster) + " ajouté au niveau " + added.stream().map(String::valueOf)
                    .collect(Collectors.joining(", ")) + "." + created;
        } else {
            boolean removed = pool.removeIf(grade -> grade.monsterId() == monster.id()
                    && (level.get() < 0 || grade.level() == level.get()));
            if (!removed) {
                return error(describe(monster) + (level.get() >= 0 ? " niveau " + level.get() : "")
                        + " n'est pas dans le pool de cette carte.");
            }
            done = describe(monster) + (level.get() >= 0 ? " niveau " + level.get() : "") + " retiré du pool.";
        }
        monsters.replaceRules(rules.withPool(pool));
        return ConsoleReply.of(ConsoleLine.success(done + " " + reload(map.get())));
    }

    private ConsoleReply listPool(Optional<MapMonsterRules> rules) {
        if (rules.isEmpty() || rules.get().pool().isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info("Aucun monstre possible sur cette carte. "
                    + "MOBPOOL ADD <monstre> [niveau] pour en ajouter."));
        }
        Map<Integer, Map<Integer, Integer>> countByLevel = new LinkedHashMap<>();
        rules.get().pool().forEach(grade -> countByLevel.computeIfAbsent(grade.monsterId(), id -> new LinkedHashMap<>())
                .merge(grade.level(), 1, Integer::sum));
        Map<Integer, MonsterTemplate> templates = monsters.findMonsters(countByLevel.keySet());
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.info("Monstres possibles (" + rules.get().groupCount() + " groupe(s), "
                + rules.get().maxGroupSize() + " monstre(s) au plus par groupe) :"));
        countByLevel.forEach((monsterId, levels) -> lines.add(ConsoleLine.info(
                Optional.ofNullable(templates.get(monsterId)).map(MapCommands::describe).orElse("Monstre " + monsterId)
                        + " : niveau " + levels.entrySet().stream()
                                .map(entry -> entry.getKey()
                                        + (entry.getValue() > 1 ? " (×" + entry.getValue() + ")" : ""))
                                .collect(Collectors.joining(", ")))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /** Replace les habitants de la carte et le montre aux joueurs présents. */
    private String reload(GameMap map) {
        MapPopulations.Repopulation repopulation = populations.repopulate(map);
        Stream.concat(repopulation.previous().npcs().stream().map(Npc::actorId),
                        repopulation.previous().monsterGroups().stream().map(MonsterGroup::actorId))
                .forEach(actorId -> tellMap(map.id(), new MapNotification.InhabitantRemoved(actorId)));
        MapPopulation current = repopulation.current();
        if (!current.npcs().isEmpty() || !current.monsterGroups().isEmpty()) {
            tellMap(map.id(), new MapNotification.InhabitantsAppeared(current.npcs(), current.monsterGroups()));
        }
        return "Carte rechargée : " + current.monsterGroups().size() + " groupe(s) de monstres, "
                + current.npcs().size() + " PNJ.";
    }

    private void tellMap(int mapId, GameNotification notification) {
        presence.playersOn(mapId).forEach(player -> player.connection().notify(notification));
    }

    private static long distinctMonsters(MapMonsterRules rules) {
        return rules.pool().stream().map(MonsterGrade::monsterId).distinct().count();
    }

    private static String describe(MonsterTemplate monster) {
        return monster.name() + " (" + monster.id() + ")";
    }

    private static String levels(MonsterTemplate monster) {
        return monster.levels().stream().distinct().map(String::valueOf).collect(Collectors.joining(", "));
    }

    private static ConsoleReply error(String text) {
        return ConsoleReply.of(ConsoleLine.error(text));
    }

    private static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
