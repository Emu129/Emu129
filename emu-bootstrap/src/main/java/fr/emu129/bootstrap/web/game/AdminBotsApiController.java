package fr.emu129.bootstrap.web.game;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;

import jakarta.servlet.http.HttpServletRequest;

/** Les bots depuis le site (page /admin/), réservés aux maîtres du jeu : leurs réglages et ce qu'ils font. */
@RestController
@RequestMapping("/api/admin/bots")
class AdminBotsApiController {

    private final ManageBotsUseCase bots;
    private final GameMasterGuard guard;

    AdminBotsApiController(ManageBotsUseCase bots, GameMasterGuard guard) {
        this.bots = bots;
        this.guard = guard;
    }

    record Choice(String id, String label) {
    }

    /** Ce qu'on peut choisir, et jusqu'où. */
    record Options(List<Choice> zones, List<Choice> activities, List<Choice> topics,
                   List<Choice> stalls, int maxBots, int maxPercent) {
    }

    /**
     * @param breeds      identifiants de classe, de 1 (Féca) à 12 (Pandawa)
     * @param helpPercent les suivants aussi, absents d'un site plus ancien : la valeur par défaut
     */
    record Settings(boolean enabled, BotPopulation.Mode mode, Integer count, Integer percent, Integer cap,
                    List<Integer> hours, Map<BotZone, Integer> zones, Map<BotActivity, Integer> activities,
                    Integer minLevel, Integer maxLevel, Set<Integer> breeds, boolean countedOnline, Integer helpPercent,
                    Boolean selling, Boolean buying, Integer dailyPurchases, Integer messagesPerHour,
                    Map<BotTopic, List<String>> phrases, BotStallMode stalls) {
    }

    record Share(String id, String label, long bots) {
    }

    record BotRow(String name, int breed, int level, String zone, String activity, int x, int y, boolean fighting) {
    }

    /** @param population tous ceux que le serveur connaît, en jeu ou non */
    record Status(int online, int target, int realPlayers, int population, long kamas, int purchasesToday,
                  List<Share> zones, List<Share> activities,
                  List<BotRow> bots) {
    }

    record Overview(Settings settings, Options options, Status status) {
    }

    record Switch(Boolean enabled) {
    }

    @GetMapping
    ResponseEntity<Object> overview(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(new Overview(toBody(bots.settings()),
                new Options(Arrays.stream(BotZone.values()).map(zone -> new Choice(zone.name(), zone.label())).toList(),
                        Arrays.stream(BotActivity.values())
                                .map(activity -> new Choice(activity.name(), activity.label())).toList(),
                        Arrays.stream(BotTopic.values()).map(topic -> new Choice(topic.name(), topic.label())).toList(),
                        Arrays.stream(BotStallMode.values()).map(mode -> new Choice(mode.name(), mode.label())).toList(),
                        BotPopulation.MAX_BOTS, BotPopulation.MAX_PERCENT),
                toBody(bots.status()))));
    }

    @PostMapping
    ResponseEntity<Object> change(@RequestBody Settings settings, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> isComplete(settings) ? answer(bots.change(toSettings(settings)))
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

    private static BotSettings toSettings(Settings body) {
        return new BotSettings(body.enabled(),
                new BotPopulation(body.mode(), body.count(), body.percent(), body.cap(), body.hours()),
                body.zones(), body.activities(), body.minLevel(), body.maxLevel(),
                body.breeds().stream().flatMap(id -> Breed.fromId(id).stream()).collect(Collectors.toSet()),
                body.countedOnline(),
                toHabits(body));
    }

    private static BotHabits toHabits(Settings body) {
        BotHabits usual = BotHabits.DEFAULT;
        return new BotHabits(Objects.requireNonNullElse(body.helpPercent(), usual.helpPercent()),
                Objects.requireNonNullElse(body.selling(), usual.selling()),
                Objects.requireNonNullElse(body.buying(), usual.buying()),
                Objects.requireNonNullElse(body.dailyPurchases(), usual.dailyPurchases()),
                new BotTalk(Objects.requireNonNullElse(body.messagesPerHour(), usual.talk().messagesPerHour()),
                        Objects.requireNonNullElse(body.phrases(), usual.talk().phrases())),
                Objects.requireNonNullElse(body.stalls(), usual.stalls()));
    }

    private static Settings toBody(BotSettings settings) {
        BotHabits habits = settings.habits();
        BotPopulation population = settings.population();
        return new Settings(settings.enabled(), population.mode(), population.count(), population.percent(),
                population.cap(), population.hourlyPercents(), settings.zones(), settings.activities(),
                settings.minLevel(), settings.maxLevel(),
                settings.breeds().stream().map(Breed::id).collect(Collectors.toCollection(TreeSet::new)),
                settings.countedOnline(), habits.helpPercent(), habits.selling(), habits.buying(), habits.dailyPurchases(),
                habits.talk().messagesPerHour(), habits.talk().phrases(), habits.stalls());
    }

    private static Status toBody(BotStatus status) {
        return new Status(status.bots().size(), status.target(), status.realPlayers(), status.population(),
                status.economy().kamas(), status.economy().purchasesToday(),
                status.byZone().entrySet().stream()
                        .map(zone -> new Share(zone.getKey().name(), zone.getKey().label(), zone.getValue())).toList(),
                status.byActivity().entrySet().stream().map(activity -> new Share(activity.getKey().name(),
                        activity.getKey().label(), activity.getValue())).toList(),
                status.bots().stream().map(AdminBotsApiController::toRow)
                        .sorted(Comparator.comparing(BotRow::name)).toList());
    }

    private static BotRow toRow(BotStatus.OnlineBot bot) {
        return new BotRow(bot.character().name().value(), bot.character().breed().id(),
                bot.character().level().value(), bot.zone().label(), bot.activity().label(),
                bot.coordinates().x(), bot.coordinates().y(), bot.fighting());
    }
}
