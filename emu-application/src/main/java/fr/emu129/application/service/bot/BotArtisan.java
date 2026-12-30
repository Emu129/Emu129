package fr.emu129.application.service.bot;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.EtherealWeapon;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.job.Recipe;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Skill;

/**
 * Les métiers des bots. Récoltes et recettes passent par les services des joueurs : mêmes durées, mêmes quantités, mêmes
 * échecs. Comme ils n'entrent dans aucun bâtiment, leurs recettes se font sans qu'on les voie à l'atelier. L'outil leur est
 * donné, lié : il ne rejoint jamais l'économie.
 */
public final class BotArtisan implements BotLabour, BotSupplies {

    private static final int WHOLE = 100;
    /** Pour chaque ouvrage, il en choisit un parmi quelques recettes : celle dont il a déjà le plus d'ingrédients. */
    private static final int IDEAS = 8;
    private static final int CRAFTS_AT_ONCE = 10;
    /** Il réunit de quoi en fabriquer quelques-uns. */
    private static final int BATCH = 3;
    private static final int CHANGE_OF_MIND_CHANCE = 15;

    private final Jobs jobs;
    private final Workshops workshops;
    private final UseInteractiveObjectUseCase scenery;
    private final InteractiveObjectRepository objects;
    private final MapRepository maps;
    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final RandomGenerator random;
    private final Map<Integer, List<JobSkill>> skillsByGraphic = new ConcurrentHashMap<>();
    private final Map<Integer, List<Spot>> spotsByMap = new ConcurrentHashMap<>();
    private final Map<CharacterId, Project> projects = new ConcurrentHashMap<>();

    public BotArtisan(Jobs jobs, Workshops workshops, UseInteractiveObjectUseCase scenery,
                      InteractiveObjectRepository objects, MapRepository maps, PresenceRegistry presence,
                      Inventories inventories, ItemTemplateRepository templates, RandomGenerator random) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.workshops = Objects.requireNonNull(workshops, "workshops");
        this.scenery = Objects.requireNonNull(scenery, "scenery");
        this.objects = Objects.requireNonNull(objects, "objects");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Ce qu'il a en tête de fabriquer. */
    private record Project(JobSkill workshop, Recipe recipe) {
    }

    // ------------------------------------------------------------------ apprendre

    /** Un personnage de son niveau a déjà pratiqué : son métier n'est pas forcément au niveau 1. */
    @Override
    public void learnTrade(CharacterId bot, Collection<Integer> reachable) {
        if (!jobs.of(bot).isEmpty()) {
            return;
        }
        int level = levelOf(bot).value();
        List<Integer> trades = reachable.stream().flatMap(map -> spotsOn(map).stream()).map(Spot::skill)
                .filter(skill -> skill.knownAt(1)).map(JobSkill::jobId).distinct()
                .filter(job -> toolFor(bot, job).isPresent()).sorted().toList();
        if (trades.isEmpty()) {
            return;
        }
        int reached = random.nextInt(1, Math.min(level, CharacterJob.MAX_LEVEL) + 1);
        jobs.setLevel(bot, trades.get(random.nextInt(trades.size())), reached);
        List<Integer> crafts = jobs.catalog().jobs().stream().filter(job -> !job.isSpecialization()).map(Job::id)
                .filter(job -> !trades.contains(job) && toolFor(bot, job).isPresent() && !workshopsOf(job).isEmpty())
                .toList();
        if (reached >= CharacterJobs.LEVEL_FOR_ANOTHER_JOB && !crafts.isEmpty()) {
            jobs.setLevel(bot, crafts.get(random.nextInt(crafts.size())), random.nextInt(1, reached + 1));
        }
    }

    private Level levelOf(CharacterId bot) {
        return presence.find(bot).map(player -> player.character().level()).orElse(new Level(Level.MIN));
    }

    private Optional<ItemTemplate> toolFor(CharacterId bot, int jobId) {
        Wearer wearer = Wearer.atLevel(levelOf(bot));
        return jobs.catalog().toolsOf(jobId).stream().flatMap(id -> templates.findById(id).stream())
                .filter(tool -> tool.level() <= wearer.level().value()
                        && Inventory.EMPTY.meetsConditions(tool, wearer))
                .min(Comparator.comparingInt(ItemTemplate::level).thenComparingInt(ItemTemplate::id));
    }

    /** L'outil en main, comme il le faut pour exercer ce métier. */
    private boolean takeTool(CharacterId bot, int jobId) {
        OptionalInt wanted = OptionalInt.of(jobId);
        if (jobs.currentJob(bot).equals(wanted)) {
            return true;
        }
        Optional<ItemTemplate> tool = toolFor(bot, jobId);
        if (tool.isEmpty()) {
            return false;
        }
        Inventory inventory = inventories.of(bot);
        if (inventory.carried(tool.get().id()) == 0) {
            inventory = inventories.apply(bot, inventory,
                    inventory.add(tool.get(), 1, BotWardrobe.bound(tool.get().roll(random))));
        }
        Inventory carried = inventory;
        carried.items().stream().filter(item -> !item.isEquipped() && item.template().id() == tool.get().id()).findFirst()
                .map(item -> carried.move(item.id(), Optional.of(EquipmentSlot.WEAPON), levelOf(bot)))
                .ifPresent(result -> {
                    if (result instanceof Inventory.MoveResult.Moved moved) {
                        inventories.apply(bot, carried, moved.changes());
                    }
                });
        return jobs.currentJob(bot).equals(wanted);
    }

    // ------------------------------------------------------------------ récolter

    @Override
    public List<Spot> workAround(OnlinePlayer bot) {
        CharacterJobs known = jobs.of(bot.character().id());
        MapLayout layout = MapLayout.of(maps.findById(bot.mapId()).orElseThrow());
        Set<Integer> spent = scenery.objectsAround(bot.character().id()).stream()
                .map(UseInteractiveObjectUseCase.ObjectFrame::cellId).collect(Collectors.toSet());
        List<Integer> players = presence.playersOn(bot.mapId()).stream()
                .filter(player -> !player.character().id().isBot())
                .map(player -> player.movement().map(MovementPath::destination).orElse(player.cellId())).toList();
        return spotsOn(bot.mapId()).stream().filter(spot -> !spent.contains(spot.cellId())
                        && known.find(spot.skill().jobId()).filter(job -> spot.skill().knownAt(job.level())).isPresent()
                        && players.stream().noneMatch(cell -> layout.areClose(cell, spot.cellId())))
                .sorted(Comparator.comparingDouble(spot -> layout.distance(bot.cellId(), spot.cellId()))).toList();
    }

    @Override
    public Duration harvest(CharacterId bot, Spot spot) {
        boolean free = presence.find(bot).filter(player -> workAround(player).contains(spot)).isPresent();
        if (free && takeTool(bot, spot.skill().jobId())
                && scenery.use(bot, spot.cellId(), spot.skill().skillId())
                        instanceof UseInteractiveObjectUseCase.Started started) {
            return Duration.ofMillis(started.durationMillis());
        }
        return Duration.ZERO;
    }

    private List<Spot> spotsOn(int mapId) {
        return spotsByMap.computeIfAbsent(mapId, id -> maps.findById(id).stream().map(MapLayout::of)
                .flatMap(layout -> layout.cells().stream()).filter(MapCell::hasInteractiveObject)
                .flatMap(cell -> skillsByGraphic.computeIfAbsent(cell.interactiveObject(), this::harvestsOf).stream()
                        .map(skill -> new Spot(cell.id(), skill)))
                .toList());
    }

    private List<JobSkill> harvestsOf(int graphic) {
        return objects.findTypeOfGraphic(graphic).stream().flatMap(type -> objects.findSkillsOn(type).stream())
                .filter(Skill::requiresJob).flatMap(skill -> jobs.catalog().skill(skill.id()).stream())
                .filter(JobSkill::isHarvest).toList();
    }

    // ------------------------------------------------------------------ fabriquer

    @Override
    public void craft(CharacterId bot) {
        Optional<Project> project = projectOf(bot);
        if (project.isEmpty() || !takeTool(bot, project.get().workshop().jobId())) {
            return;
        }
        int crafted = 0;
        Optional<Map<ItemId, Integer>> placed = gather(bot, project.get().recipe());
        while (placed.isPresent() && crafted < CRAFTS_AT_ONCE) {
            workshops.craft(Workshops.Order.alone(presence.find(bot).orElseThrow().character(),
                    project.get().workshop().skillId(), placed.get()));
            crafted++;
            placed = gather(bot, project.get().recipe());
        }
        if (crafted > 0 || random.nextInt(WHOLE) < CHANGE_OF_MIND_CHANCE) {
            projects.remove(bot);
        }
    }

    @Override
    public Set<Integer> keptBy(CharacterId bot) {
        return projectOf(bot).map(project -> project.recipe().ingredients().keySet()).orElse(Set.of());
    }

    @Override
    public Map<Integer, Integer> wantedBy(CharacterId bot) {
        return projectOf(bot).map(project -> project.recipe().missingFor(BATCH, stockOf(bot))).orElse(Map.of());
    }

    private Optional<Project> projectOf(CharacterId bot) {
        return Optional.ofNullable(projects.get(bot)).or(() -> {
            Optional<Project> imagined = imagine(bot);
            imagined.ifPresent(project -> projects.put(bot, project));
            return imagined;
        });
    }

    private Optional<Project> imagine(CharacterId bot) {
        List<Project> possible = new ArrayList<>();
        for (CharacterJob job : jobs.of(bot).all()) {
            for (JobSkill workshop : workshopsOf(job.jobId())) {
                jobs.catalog().recipesOf(workshop.skillId()).stream()
                        .filter(recipe -> recipe.ingredients().size() <= Crafting.slots(job.level()))
                        .forEach(recipe -> possible.add(new Project(workshop, recipe)));
            }
        }
        if (possible.isEmpty()) {
            return Optional.empty();
        }
        Map<Integer, Integer> stock = stockOf(bot);
        return Stream.generate(() -> possible.get(random.nextInt(possible.size()))).limit(IDEAS)
                .max(Comparator.comparingDouble(project -> project.recipe().ingredients().keySet().stream()
                        .filter(stock::containsKey).count() / (double) project.recipe().ingredients().size()));
    }

    /** Ses ateliers de fabrication : ni forgemagie, ni réparation. */
    private List<JobSkill> workshopsOf(int jobId) {
        return jobs.catalog().skillsOf(jobId).stream().filter(skill -> !skill.isHarvest()
                && jobs.catalog().forgedItemType(skill.skillId()).isEmpty()
                && EtherealWeapon.typeRepairedBy(skill.skillId()).isEmpty()
                && !jobs.catalog().recipesOf(skill.skillId()).isEmpty()).toList();
    }

    private Map<Integer, Integer> stockOf(CharacterId bot) {
        Map<Integer, Integer> stock = new HashMap<>();
        inventories.of(bot).items().stream().filter(Item::canLeaveBag)
                .forEach(item -> stock.merge(item.template().id(), item.quantity(), Integer::sum));
        return stock;
    }

    /** De quoi faire cette recette une fois ; vide s'il lui manque quelque chose. */
    private Optional<Map<ItemId, Integer>> gather(CharacterId bot, Recipe recipe) {
        Map<Integer, Integer> needed = new HashMap<>(recipe.ingredients());
        Map<ItemId, Integer> placed = new HashMap<>();
        for (Item item : inventories.of(bot).items()) {
            int missing = needed.getOrDefault(item.template().id(), 0);
            if (missing > 0 && item.canLeaveBag()) {
                int taken = Math.min(missing, item.quantity());
                placed.put(item.id(), taken);
                needed.merge(item.template().id(), -taken, Integer::sum);
            }
        }
        return needed.values().stream().allMatch(missing -> missing == 0) ? Optional.of(placed) : Optional.empty();
    }
}
