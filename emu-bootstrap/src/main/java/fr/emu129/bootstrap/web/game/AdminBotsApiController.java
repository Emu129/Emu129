package fr.emu129.bootstrap.web.game;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.application.port.in.bot.WatchBotsUseCase;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotGrowth;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPace;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;

import jakarta.servlet.http.HttpServletRequest;

/** Les bots depuis le site (page /admin/), réservés aux maîtres du jeu : leurs réglages et ce qu'ils font. */
@RestController
@RequestMapping("/api/admin/bots")
class AdminBotsApiController {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ISO_INSTANT;

    private final ManageBotsUseCase bots;
    private final WatchBotsUseCase watch;
    private final GameMasterGuard guard;

    AdminBotsApiController(ManageBotsUseCase bots, WatchBotsUseCase watch, GameMasterGuard guard) {
        this.bots = bots;
        this.watch = watch;
        this.guard = guard;
    }

    record Choice(String id, String label) {
    }

    /**
     * Ce qu'on peut choisir, et jusqu'où.
     *
     * @param tower le nom de la tour où ils peuvent se battre ; vide si ce serveur n'en a pas
     */
    record Options(List<Choice> zones, List<Choice> activities, List<Choice> topics,
                   List<Choice> stalls, int maxBots, int maxPercent, int minJournal, int maxJournal, int maxDailyReports,
                   boolean canReport, int minExperience, int maxExperience,
                   int maxFollowers, String tower) {
    }

    /**
     * @param breeds      identifiants de classe, de 1 (Féca) à 12 (Pandawa)
     * @param helpPercent les suivants aussi, absents d'un site plus ancien : la valeur par défaut, ou l'actuelle
     *                    pour ce qu'on relève de leurs actions et leur progression
     */
    record Settings(boolean enabled, BotPopulation.Mode mode, Integer count, Integer percent, Integer cap,
                    List<Integer> hours, Map<BotZone, Integer> zones, Map<BotActivity, Integer> activities,
                    Integer minLevel, Integer maxLevel, Set<Integer> breeds, boolean countedOnline, Integer helpPercent,
                    Boolean selling, Boolean buying, Integer dailyPurchases, Integer messagesPerHour,
                    Map<BotTopic, List<String>> phrases, BotStallMode stalls, Boolean watching, Integer journalSize,
                    Boolean reporting, Integer dailyReports, Boolean fromStart, Integer experiencePercent,
                    Integer groupPercent, Integer followers, Boolean geared, Integer towerPercent) {
    }

    /** @param ticket vide tant qu'elle n'a pas été signalée */
    record AnomalyRow(String kind, String summary, String journal, String firstSeen, String lastSeen, long occurrences,
                      String ticket) {
    }

    record ActionRow(String at, int map, int cell, String kind, String target, String result) {
    }

    record Share(String id, String label, long bots) {
    }

    record BotRow(String name, int breed, int level, String zone, String activity, int x, int y, boolean fighting,
                  String pace) {
    }

    /** @param bots combien de bots dans ces dix niveaux, à partir de {@code from} */
    record Levels(int from, long bots) {
    }

    /** @param population tous ceux que le serveur connaît, en jeu ou non : {@code levels} aussi */
    record Status(int online, int target, int realPlayers, int population, long kamas, int purchasesToday,
                  List<Share> zones, List<Share> activities,
                  List<Levels> levels, List<BotRow> bots) {
    }

    record Overview(Settings settings, Options options, Status status) {
    }

    record Switch(Boolean enabled) {
    }

    @GetMapping
    ResponseEntity<Object> overview(HttpServletRequest request) {
        BotStatus status = bots.status();
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(new Overview(toBody(bots.settings()),
                new Options(Arrays.stream(BotZone.values()).map(zone -> new Choice(zone.name(), zone.label())).toList(),
                        Arrays.stream(BotActivity.values())
                                .map(activity -> new Choice(activity.name(), activity.label())).toList(),
                        Arrays.stream(BotTopic.values()).map(topic -> new Choice(topic.name(), topic.label())).toList(),
                        Arrays.stream(BotStallMode.values()).map(mode -> new Choice(mode.name(), mode.label())).toList(),
                        BotPopulation.MAX_BOTS, BotPopulation.MAX_PERCENT, BotWatch.MIN_JOURNAL, BotWatch.MAX_JOURNAL,
                        BotWatch.MAX_DAILY_REPORTS, watch.canReport(), BotGrowth.MIN_PERCENT,
                        BotGrowth.MAX_PERCENT, BotHabits.MAX_FOLLOWERS, status.tower().orElse("")),
                toBody(status))));
    }

    @PostMapping
    ResponseEntity<Object> change(@RequestBody Settings settings, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> isComplete(settings)
                ? answer(bots.change(toSettings(settings, bots.settings())))
                : ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_request"));
    }

    /** Tout couper, ou tout rallumer, sans toucher au reste. */
    @PostMapping("/switch")
    ResponseEntity<Object> switchTo(@RequestBody Switch wanted, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(bots.switchTo(Boolean.TRUE.equals(wanted.enabled()))));
    }

    /** Oublier tous les bots connus : d'autres les remplaceront. */
    @PostMapping("/renew")
    ResponseEntity<Object> renew(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> {
            bots.renew();
            return ResponseEntity.noContent().build();
        });
    }

    /** Ce qu'ils ont relevé, le plus récent d'abord. */
    @GetMapping("/anomalies")
    ResponseEntity<Object> anomalies(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(watch.anomalies().stream()
                .map(anomaly -> new AnomalyRow(anomaly.kind().label(), anomaly.summary(), anomaly.extract(),
                        TIME.format(anomaly.firstSeen()), TIME.format(anomaly.lastSeen()), anomaly.occurrences(),
                        anomaly.ticket().map(BotAnomaly.Ticket::key).orElse(""))).toList()));
    }

    @PostMapping("/anomalies/forget")
    ResponseEntity<Object> forgetAnomalies(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> {
            watch.forgetAnomalies();
            return ResponseEntity.noContent().build();
        });
    }

    /** Les dernières actions d'un bot en jeu. */
    @GetMapping("/journal")
    ResponseEntity<Object> journal(@RequestParam("name") String name, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(watch.journalOf(name).stream()
                .map(action -> new ActionRow(TIME.format(action.at()), action.place().mapId(), action.place().cellId(),
                        action.kind().label(), action.target(), action.result())).toList()));
    }

    private static ResponseEntity<Object> answer(Set<BotSettings.Problem> problems) {
        return problems.stream().findFirst()
                .map(problem -> ApiErrors.error(HttpStatus.BAD_REQUEST, "bots_" + problem.name().toLowerCase(Locale.ROOT)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private static boolean isComplete(Settings body) {
        return body.mode() != null && body.count() != null && body.percent() != null && body.cap() != null
                && isFull(body.hours()) && body.zones() != null && isFull(body.zones().values())
                && body.activities() != null && isFull(body.activities().values()) && body.minLevel() != null
                && body.maxLevel() != null && isFull(body.breeds());
    }

    private static boolean isFull(Collection<Integer> values) {
        return values != null && values.stream().noneMatch(Objects::isNull);
    }

    private static BotSettings toSettings(Settings body, BotSettings current) {
        return new BotSettings(body.enabled(),
                new BotPopulation(body.mode(), body.count(), body.percent(), body.cap(), body.hours()),
                body.zones(), body.activities(), body.minLevel(), body.maxLevel(),
                body.breeds().stream().flatMap(id -> Breed.fromId(id).stream()).collect(Collectors.toSet()),
                body.countedOnline(),
                toHabits(body, current.habits()), toWatch(body, current.watch()), toGrowth(body, current.growth()));
    }

    /** @param usual ce qui reste en vigueur quand un site plus ancien n'en dit rien */
    private static BotWatch toWatch(Settings body, BotWatch usual) {
        return new BotWatch(Objects.requireNonNullElse(body.watching(), usual.enabled()),
                Objects.requireNonNullElse(body.journalSize(), usual.journalSize()),
                Objects.requireNonNullElse(body.reporting(), usual.reporting()),
                Objects.requireNonNullElse(body.dailyReports(), usual.dailyReports()));
    }

    private static BotGrowth toGrowth(Settings body, BotGrowth usual) {
        return new BotGrowth(Objects.requireNonNullElse(body.fromStart(), usual.fromStart()),
                Objects.requireNonNullElse(body.experiencePercent(), usual.experiencePercent()),
                Objects.requireNonNullElse(body.geared(), usual.geared()));
    }

    private static BotHabits toHabits(Settings body, BotHabits usual) {
        return new BotHabits(Objects.requireNonNullElse(body.helpPercent(), usual.helpPercent()),
                Objects.requireNonNullElse(body.groupPercent(), usual.groupPercent()),
                Objects.requireNonNullElse(body.followers(), usual.followers()),
                Objects.requireNonNullElse(body.selling(), usual.selling()),
                Objects.requireNonNullElse(body.buying(), usual.buying()),
                Objects.requireNonNullElse(body.dailyPurchases(), usual.dailyPurchases()),
                new BotTalk(Objects.requireNonNullElse(body.messagesPerHour(), usual.talk().messagesPerHour()),
                        Objects.requireNonNullElse(body.phrases(), usual.talk().phrases())),
                Objects.requireNonNullElse(body.stalls(), usual.stalls()),
                Objects.requireNonNullElse(body.towerPercent(), usual.towerPercent()));
    }

    private static Settings toBody(BotSettings settings) {
        BotHabits habits = settings.habits();
        BotPopulation population = settings.population();
        return new Settings(settings.enabled(), population.mode(), population.count(), population.percent(),
                population.cap(), population.hourlyPercents(), settings.zones(), settings.activities(),
                settings.minLevel(), settings.maxLevel(),
                settings.breeds().stream().map(Breed::id).collect(Collectors.toCollection(TreeSet::new)),
                settings.countedOnline(), habits.helpPercent(), habits.selling(), habits.buying(), habits.dailyPurchases(),
                habits.talk().messagesPerHour(), habits.talk().phrases(), habits.stalls(),
                settings.watch().enabled(), settings.watch().journalSize(), settings.watch().reporting(),
                settings.watch().dailyReports(), settings.growth().fromStart(),
                settings.growth().experiencePercent(), habits.groupPercent(), habits.followers(),
                settings.growth().geared(), habits.towerPercent());
    }

    private static Status toBody(BotStatus status) {
        return new Status(status.bots().size(), status.target(), status.realPlayers(), status.population(),
                status.economy().kamas(), status.economy().purchasesToday(),
                Stream.concat(status.byZone().entrySet().stream()
                                .map(zone -> new Share(zone.getKey().name(), zone.getKey().label(), zone.getValue())),
                        status.tower().filter(tower -> status.climbers() > 0).stream()
                                .map(tower -> new Share("TOWER", tower, status.climbers()))).toList(),
                status.byActivity().entrySet().stream().map(activity -> new Share(activity.getKey().name(),
                        activity.getKey().label(), activity.getValue())).toList(),
                status.levels().entrySet().stream().map(level -> new Levels(level.getKey(), level.getValue())).toList(),
                status.bots().stream().map(bot -> toRow(bot, status.tower()))
                        .sorted(Comparator.comparing(BotRow::name)).toList());
    }

    private static BotRow toRow(BotStatus.OnlineBot bot, Optional<String> tower) {
        return new BotRow(bot.character().name().value(), bot.character().breed().id(),
                bot.character().level().value(), tower.filter(name -> bot.climbing()).orElse(bot.zone().label()),
                bot.activity().label(),
                bot.coordinates().x(), bot.coordinates().y(), bot.fighting(),
                BotPace.of(bot.character().id()).label());
    }
}
