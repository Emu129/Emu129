package fr.emu129.application.service.game;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Stream;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;
import fr.emu129.domain.scene.ExitGuard;
import fr.emu129.domain.scene.NpcVeil;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;

/**
 * Ce que les modules de gameplay ajoutent au monde : objets, PNJ, dialogues, quêtes, cartes et sorties de carte. Rien n'en est
 * écrit dans la base monde : tout disparaît avec le module.
 */
public final class ExtensionWorld {

    private final Map<Integer, ItemTemplate> items = new ConcurrentHashMap<>();
    private final Map<Integer, List<UseAction>> useActions = new ConcurrentHashMap<>();
    private final Map<Integer, Long> worths = new ConcurrentHashMap<>();
    private final Map<Integer, UseRule> useRules = new ConcurrentHashMap<>();
    private final Map<Integer, NpcTemplate> npcs = new ConcurrentHashMap<>();
    private final List<NpcSpawn> spawns = new CopyOnWriteArrayList<>();
    private final Map<Integer, List<NpcBarter>> barters = new ConcurrentHashMap<>();
    private final Map<Integer, List<NpcTokenSale>> tokenSales = new ConcurrentHashMap<>();
    private final Map<Integer, Supplier<NpcQuestion>> questions = new ConcurrentHashMap<>();
    private final Map<Integer, NpcAnswer> answers = new ConcurrentHashMap<>();
    private final Map<Integer, Quest> quests = new ConcurrentHashMap<>();
    private final Map<MapPosition, Teleporter> exits = new ConcurrentHashMap<>();
    private final Map<MapPosition, ExitGuard> guards = new ConcurrentHashMap<>();
    private final Map<Integer, StepWatcher> watchers = new ConcurrentHashMap<>();
    private final Map<MapPosition, TouchWatcher> touches = new ConcurrentHashMap<>();
    private final Set<MapPosition> removedNpcs = ConcurrentHashMap.newKeySet();
    private final Map<Integer, NpcVeil> veils = new ConcurrentHashMap<>();
    private final Map<Integer, AddedMap> maps = new ConcurrentHashMap<>();
    private final AtomicReference<BotTower> botTower = new AtomicReference<>();

    public void addItem(ItemTemplate item, List<UseAction> itsUseActions) {
        add(items, item.id(), item, "Item");
        useActions.put(item.id(), List.copyOf(itsUseActions));
    }

    /** Ce que vaut un de ces objets entre joueurs, en kamas. */
    public void addWorth(int itemId, long kamas) {
        if (kamas <= 0) {
            throw new IllegalArgumentException("Item " + itemId + " cannot be worth " + kamas);
        }
        add(worths, itemId, kamas, "Worth of item");
    }

    public OptionalLong worthOf(int itemId) {
        Long worth = worths.get(itemId);
        return worth == null ? OptionalLong.empty() : OptionalLong.of(worth);
    }

    /** Vrai si cet objet vient d'un module, et non du jeu. */
    public boolean addsItem(int itemId) {
        return items.containsKey(itemId);
    }

    public void addUseRule(int itemId, UseRule rule) {
        add(useRules, itemId, rule, "Use rule of item");
    }

    public void addNpc(NpcTemplate npc) {
        add(npcs, npc.id(), npc, "NPC");
    }

    public void placeNpc(NpcSpawn spawn) {
        spawns.add(Objects.requireNonNull(spawn, "spawn"));
    }

    /** Retire le PNJ que le jeu place ici. */
    public void removeNpc(MapPosition position) {
        removedNpcs.add(position);
    }

    public void addBarters(int npcTemplateId, List<NpcBarter> added) {
        barters.merge(npcTemplateId, List.copyOf(added),
                (one, other) -> Stream.concat(one.stream(), other.stream()).toList());
    }

    public void addTokenSales(int npcTemplateId, List<NpcTokenSale> added) {
        add(tokenSales, npcTemplateId, List.copyOf(added), "Token shop of NPC");
    }

    public void addQuestion(NpcQuestion question) {
        addQuestion(question.id(), () -> question);
    }

    /** Une question refaite chaque fois qu'un PNJ la pose. */
    public void addQuestion(int id, Supplier<NpcQuestion> question) {
        add(questions, id, question, "Question");
    }

    public void addAnswer(NpcAnswer answer) {
        add(answers, answer.id(), answer, "Answer");
    }

    public void addQuest(Quest quest) {
        add(quests, quest.id(), quest, "Quest");
    }

    public void addExit(Teleporter exit) {
        add(exits, exit.location(), exit, "Exit");
    }

    /** Garde la sortie de cette cellule, ajoutée par un module ou non. */
    public void guardExit(MapPosition location, ExitGuard guard) {
        add(guards, location, guard, "Guard of exit");
    }

    public void watchSteps(int mapId, StepWatcher watcher) {
        add(watchers, mapId, watcher, "Steps on map");
    }

    /** Qui suit les pas des joueurs sur cette carte. */
    public Optional<StepWatcher> watcherOf(int mapId) {
        return Optional.ofNullable(watchers.get(mapId));
    }

    public void watchTouch(MapPosition object, TouchWatcher watcher) {
        add(touches, object, watcher, "Touch of object");
    }

    /** Qui suit ceux qui touchent cet objet du décor. */
    public Optional<TouchWatcher> touchWatcherOf(MapPosition object) {
        return Optional.ofNullable(touches.get(object));
    }

    /** Cache les PNJ de ce modèle à ceux que le voile désigne. */
    public void veilNpc(int templateId, NpcVeil veil) {
        add(veils, templateId, veil, "Veil of NPC");
    }

    public boolean hidesNpc(int templateId, CharacterId player) {
        NpcVeil veil = veils.get(templateId);
        return veil != null && veil.hidesFrom(player);
    }

    Optional<ExitGuard> guardOf(MapPosition location) {
        return Optional.ofNullable(guards.get(location));
    }

    public void addMap(AddedMap map) {
        add(maps, map.id(), map, "Map");
    }

    public void openToBots(BotTower tower) {
        if (!botTower.compareAndSet(null, Objects.requireNonNull(tower, "tower"))) {
            throw new IllegalArgumentException("Bots already have a tower");
        }
    }

    /** La tour où les bots se battent ; vide si aucun module n'en a. */
    public Optional<BotTower> botTower() {
        return Optional.ofNullable(botTower.get());
    }

    private static <K, V> void add(Map<K, V> known, K key, V value, String kind) {
        if (known.putIfAbsent(key, value) != null) {
            throw new IllegalArgumentException(kind + " " + key + " is already added");
        }
    }

    /** Les objets de cette base, avec ceux des modules. */
    public ItemTemplateRepository over(ItemTemplateRepository world) {
        return new ExtendedItems(Objects.requireNonNull(world, "world"));
    }

    /** Les PNJ de cette base, avec ceux des modules. */
    public NpcRepository over(NpcRepository world) {
        return new ExtendedNpcs(Objects.requireNonNull(world, "world"));
    }

    /** Les quêtes de cette base, avec celles des modules. */
    public QuestRepository over(QuestRepository world) {
        return new ExtendedQuests(Objects.requireNonNull(world, "world"));
    }

    /** Les sorties de carte de cette base, avec celles des modules. */
    public TeleporterRepository over(TeleporterRepository world) {
        return new ExtendedExits(Objects.requireNonNull(world, "world"));
    }

    /** Les cartes de cette base, avec celles des modules. */
    public MapRepository over(MapRepository world) {
        return new ExtendedMaps(Objects.requireNonNull(world, "world"));
    }

    private final class ExtendedItems implements ItemTemplateRepository {

        private final ItemTemplateRepository world;

        private ExtendedItems(ItemTemplateRepository world) {
            this.world = world;
        }

        @Override
        public Optional<ItemTemplate> findById(int id) {
            return Optional.ofNullable(items.get(id)).or(() -> world.findById(id));
        }

        @Override
        public Map<Integer, ItemTemplate> findByIds(Collection<Integer> ids) {
            Map<Integer, ItemTemplate> found = new HashMap<>(
                    world.findByIds(ids.stream().filter(id -> !items.containsKey(id)).toList()));
            ids.stream().filter(items::containsKey).forEach(id -> found.put(id, items.get(id)));
            return found;
        }

        @Override
        public List<ItemTemplate> findSoldBy(int npcTemplateId) {
            return world.findSoldBy(npcTemplateId);
        }

        @Override
        public List<NpcTokenSale> findTokenSalesOf(int npcTemplateId) {
            return tokenSales.getOrDefault(npcTemplateId, List.of());
        }

        @Override
        public List<NpcBarter> findBartersOf(int npcTemplateId) {
            return Stream.concat(world.findBartersOf(npcTemplateId).stream(),
                    barters.getOrDefault(npcTemplateId, List.of()).stream()).toList();
        }

        @Override
        public Optional<ItemSet> findSet(int setId) {
            return world.findSet(setId);
        }

        @Override
        public List<ItemSet> findSetsNamed(String text) {
            return world.findSetsNamed(text);
        }

        @Override
        public List<ItemSet> findSetsContaining(int templateId) {
            return world.findSetsContaining(templateId);
        }

        @Override
        public List<UseAction> findUseActions(int templateId) {
            List<UseAction> added = useActions.get(templateId);
            return added == null ? world.findUseActions(templateId) : added;
        }

        @Override
        public Optional<UseRule> findUseRule(int templateId) {
            return Optional.ofNullable(useRules.get(templateId)).or(() -> world.findUseRule(templateId));
        }

        /** Un objet que le module redéfinit est ce qu'il en dit, même si le jeu n'en avait que l'apparence. */
        @Override
        public boolean isCosmetic(int templateId) {
            return !items.containsKey(templateId) && world.isCosmetic(templateId);
        }

        @Override
        public boolean isTargetable(int templateId) {
            return world.isTargetable(templateId);
        }
    }

    private final class ExtendedNpcs implements NpcRepository {

        private final NpcRepository world;

        private ExtendedNpcs(NpcRepository world) {
            this.world = world;
        }

        @Override
        public int countSpawns() {
            return world.countSpawns() - removedNpcs.size() + spawns.size();
        }

        @Override
        public List<NpcSpawn> findSpawnsOn(int mapId) {
            return Stream.concat(
                    world.findSpawnsOn(mapId).stream().filter(spawn -> !removedNpcs.contains(spawn.position())),
                    spawns.stream().filter(spawn -> spawn.position().mapId() == mapId)).toList();
        }

        @Override
        public Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids) {
            Map<Integer, NpcTemplate> found = new HashMap<>(world.findTemplates(ids));
            ids.stream().filter(npcs::containsKey).forEach(id -> found.put(id, npcs.get(id)));
            return found;
        }

        @Override
        public Optional<NpcQuestion> findQuestion(int id) {
            return Optional.ofNullable(questions.get(id)).map(Supplier::get).or(() -> world.findQuestion(id));
        }

        @Override
        public Optional<NpcAnswer> findAnswer(int id) {
            return Optional.ofNullable(answers.get(id)).or(() -> world.findAnswer(id));
        }

        @Override
        public OptionalInt findGreetingOn(int mapId, int templateId) {
            return world.findGreetingOn(mapId, templateId);
        }

        @Override
        public List<DialogPassage> findPassages(int mapId, int questionId) {
            return world.findPassages(mapId, questionId);
        }

        @Override
        public OptionalInt findCurrency(int templateId) {
            return world.findCurrency(templateId);
        }

        @Override
        public void placeNpc(NpcSpawn spawn) {
            world.placeNpc(spawn);
        }

        @Override
        public boolean removeNpc(MapPosition position) {
            return world.removeNpc(position);
        }
    }

    private final class ExtendedQuests implements QuestRepository {

        private final QuestRepository world;

        private ExtendedQuests(QuestRepository world) {
            this.world = world;
        }

        @Override
        public Optional<Quest> findQuest(int questId) {
            return Optional.ofNullable(quests.get(questId)).or(() -> world.findQuest(questId));
        }

        @Override
        public Optional<Quest> findQuestOfObjective(int objectiveId) {
            return quests.values().stream().filter(quest -> quest.stepOf(objectiveId).isPresent()).findFirst()
                    .or(() -> world.findQuestOfObjective(objectiveId));
        }

        @Override
        public List<QuestGreeting> findGreetings(int npcTemplateId) {
            return world.findGreetings(npcTemplateId);
        }

        @Override
        public boolean completedByDialog(int objectiveId) {
            return world.completedByDialog(objectiveId) || answers.values().stream()
                    .anyMatch(answer -> answer.actions().contains(new AnswerAction.CompleteObjective(objectiveId)));
        }

        @Override
        public Optional<Integer> findQuestIdOfStep(int stepId) {
            return quests.values().stream().filter(quest -> quest.step(stepId).isPresent()).map(Quest::id).findFirst()
                    .or(() -> world.findQuestIdOfStep(stepId));
        }

        @Override
        public List<CityQuest> findCityQuests() {
            return world.findCityQuests();
        }

        @Override
        public List<OrderQuest> findOrderQuests() {
            return world.findOrderQuests();
        }
    }

    private final class ExtendedExits implements TeleporterRepository {

        private final TeleporterRepository world;

        private ExtendedExits(TeleporterRepository world) {
            this.world = world;
        }

        @Override
        public Optional<Teleporter> findAt(MapPosition location) {
            return Optional.ofNullable(exits.get(location)).or(() -> world.findAt(location));
        }

        @Override
        public List<Teleporter> findOnMap(int mapId) {
            return Stream.concat(
                    world.findOnMap(mapId).stream().filter(exit -> !exits.containsKey(exit.location())),
                    exits.values().stream().filter(exit -> exit.location().mapId() == mapId)).toList();
        }

        @Override
        public int count() {
            return world.count() + exits.size();
        }

        @Override
        public void save(Teleporter teleporter) {
            world.save(teleporter);
        }

        @Override
        public void remove(MapPosition location) {
            world.remove(location);
        }
    }

    /** L'alignement sur le client ({@code findAll}, {@code updateAll}) ne regarde que les cartes de la base. */
    private final class ExtendedMaps implements MapRepository {

        private final MapRepository world;

        private ExtendedMaps(MapRepository world) {
            this.world = world;
        }

        private Optional<AddedMap> added(int mapId) {
            return Optional.ofNullable(maps.get(mapId));
        }

        private Stream<MapPlace> addedAt(int x, int y) {
            return maps.values().stream().filter(map -> map.coordinates().x() == x && map.coordinates().y() == y)
                    .map(AddedMap::place);
        }

        @Override
        public Optional<GameMap> findById(int mapId) {
            return added(mapId).map(map -> map.place().map()).or(() -> world.findById(mapId));
        }

        @Override
        public int count() {
            return world.count();
        }

        @Override
        public List<GameMap> findByCoordinates(int x, int y) {
            return Stream.concat(world.findByCoordinates(x, y).stream().filter(map -> !maps.containsKey(map.id())),
                    addedAt(x, y).map(MapPlace::map)).toList();
        }

        @Override
        public List<GameMap> findAll() {
            return world.findAll();
        }

        @Override
        public void updateAll(Collection<GameMap> updated) {
            world.updateAll(updated);
        }

        @Override
        public Optional<MapPlace> findPlace(int mapId) {
            return added(mapId).map(AddedMap::place).or(() -> world.findPlace(mapId));
        }

        @Override
        public OptionalInt findAreaId(int mapId) {
            return added(mapId).map(map -> OptionalInt.of(map.areaId())).orElseGet(() -> world.findAreaId(mapId));
        }

        @Override
        public List<MapPlace> findPlacesAt(int x, int y) {
            return Stream.concat(
                    world.findPlacesAt(x, y).stream().filter(place -> !maps.containsKey(place.map().id())),
                    addedAt(x, y)).toList();
        }

        @Override
        public Optional<FightPlaces> findFightPlaces(int mapId) {
            return added(mapId).flatMap(AddedMap::fightPlaces).or(() -> world.findFightPlaces(mapId));
        }

        @Override
        public void saveFightPlaces(int mapId, FightPlaces places) {
            world.saveFightPlaces(mapId, places);
        }

        @Override
        public MapCapabilities findCapabilities(int mapId) {
            return added(mapId).map(AddedMap::capabilities).orElseGet(() -> world.findCapabilities(mapId));
        }
    }
}
