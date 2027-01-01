package fr.emu129.application.service.bot;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.world.MapPosition;

/**
 * Regarde vivre les bots : il tient le journal de chacun et relève ce qui cloche. Il ne change rien à ce qu'ils font. Appelé
 * par le fil des bots et par ceux des combats.
 */
public final class BotWatchman {

    /** Départs ratés d'affilée avant de le croire bloqué. */
    static final int STUCK_TRIES = 8;
    /** Lancers sans effet d'un sort qui n'en a jamais eu, avant de le croire cassé. */
    static final int EMPTY_CASTS = 5;
    static final int FIGHTS_WITHOUT_EXPERIENCE = 3;
    private static final Duration BETWEEN_INSPECTIONS = Duration.ofHours(6);
    private static final int EXTRACT = 40;
    private static final int DEEPEST_CAUSE = 10;
    private static final String OWN_CODE = "fr.emu129.";

    private final PresenceRegistry presence;
    private final BotInspector inspector;
    private final BotAnomalies anomalies;
    private final CombatDataRepository combatData;
    private final Clock clock;
    private final Map<CharacterId, Watched> bots = new ConcurrentHashMap<>();
    private final Map<Integer, Instant> inspected = new HashMap<>();
    private final Set<Integer> workingSpells = new HashSet<>();
    private final Map<Integer, Integer> emptyCasts = new HashMap<>();
    private final Map<String, Integer> uselessFights = new HashMap<>();
    private volatile BotWatch watch = BotWatch.DEFAULT;

    public BotWatchman(PresenceRegistry presence, BotInspector inspector, BotAnomalies anomalies,
                       CombatDataRepository combatData, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inspector = Objects.requireNonNull(inspector, "inspector");
        this.anomalies = Objects.requireNonNull(anomalies, "anomalies");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Ce qu'on sait d'un bot en jeu. Seul le fil des bots compte ses départs ratés. */
    private static final class Watched {

        private final BotJournal journal;
        private final BotFightWatch fight;
        private MapPosition lastPlace;
        private int failedDepartures;

        Watched(BotJournal journal, BotFightWatch fight, MapPosition place) {
            this.journal = journal;
            this.fight = fight;
            this.lastPlace = place;
        }
    }

    /** Coupé, il oublie ce qu'il savait de chacun. */
    void obey(BotWatch wanted) {
        watch = wanted;
        if (!wanted.enabled()) {
            bots.clear();
        }
    }

    // ------------------------------------------------------------------ le journal

    void arrived(CharacterId bot, String name, String activity) {
        note(bot, name, BotAction.Kind.ARRIVAL, "", activity);
    }

    void left(CharacterId bot) {
        note(bot, BotAction.Kind.DEPARTURE, "", "quitte le jeu");
        bots.remove(bot);
    }

    void note(CharacterId bot, BotAction.Kind kind, String target, String result) {
        String name = presence.find(bot).map(player -> player.character().name().value()).orElse("");
        note(bot, name, kind, target, result);
    }

    private void note(CharacterId bot, String name, BotAction.Kind kind, String target, String result) {
        if (watch.enabled()) {
            Optional<MapPosition> place = presence.find(bot).map(OnlinePlayer::character)
                    .map(character -> character.position());
            // Il vient d'arriver, ou l'on vient de se mettre à regarder.
            Watched watched = place.isEmpty() ? bots.get(bot) : bots.computeIfAbsent(bot,
                    id -> new Watched(new BotJournal(name), new BotFightWatch(this, id), place.get()));
            if (watched != null) {
                place.ifPresent(here -> watched.lastPlace = here);
                watched.journal.add(new BotAction(clock.instant(), watched.lastPlace, kind, target, result),
                        watch.journalSize());
            }
        }
    }

    List<BotAction> journalOf(String botName) {
        return bots.values().stream().map(watched -> watched.journal)
                .filter(journal -> journal.botName().equalsIgnoreCase(botName)).findFirst()
                .map(BotJournal::actions).orElse(List.of());
    }

    // ------------------------------------------------------------------ ce qui cloche

    void report(CharacterId bot, BotAnomaly.Kind kind, String subject, String summary) {
        if (watch.enabled()) {
            anomalies.seen(kind, subject, summary, () -> extractOf(bot), clock.instant());
        }
    }

    private String extractOf(CharacterId bot) {
        Watched watched = bots.get(bot);
        if (watched == null) {
            return "";
        }
        List<BotAction> actions = watched.journal.actions();
        return actions.subList(Math.max(0, actions.size() - EXTRACT), actions.size()).stream().map(BotAction::describe)
                .collect(Collectors.joining("\n"));
    }

    /** @param target où il voulait aller */
    void walked(CharacterId bot, String target, boolean found) {
        note(bot, BotAction.Kind.WALK, target, found ? "en route" : "aucun chemin");
    }

    /**
     * @param found  faux si aucun bord de la carte n'est à sa portée
     * @param exists vrai si seul un obstacle de passage l'en sépare, comme le blé qui repousse autour de lui
     */
    void soughtExit(CharacterId bot, boolean found, boolean exists) {
        if (!found) {
            walked(bot, "vers une autre carte", false);
        }
        Watched watched = bots.get(bot);
        if (watched == null) {
            return;
        }
        watched.failedDepartures = exists ? 0 : watched.failedDepartures + 1;
        if (watched.failedDepartures == STUCK_TRIES) {
            watched.failedDepartures = 0;
            MapPosition place = watched.lastPlace;
            report(bot, BotAnomaly.Kind.STUCK, "map:" + place.mapId(), "Aucune sortie de la carte " + place.mapId()
                    + " n'est accessible depuis la cellule " + place.cellId());
        }
    }

    /** @param landed faux si l'on ne peut pas se tenir où mène ce passage */
    void changedMap(CharacterId bot, MapPosition from, MapPosition arrival, boolean landed) {
        String way = from.mapId() + ":" + from.cellId() + " vers " + arrival.mapId() + ":" + arrival.cellId();
        note(bot, BotAction.Kind.MAP_CHANGE, way, landed ? "arrivé" : "arrivée impossible");
        if (!landed) {
            report(bot, BotAnomaly.Kind.NO_ANSWER, "passage:" + from.mapId() + ">" + arrival.mapId(),
                    "Le passage de la carte " + from.mapId() + " (cellule " + from.cellId() + ") mène à une cellule où l'on"
                            + " ne peut pas se tenir : carte " + arrival.mapId() + ", cellule " + arrival.cellId());
        }
    }

    /** De temps en temps, un bot essaie les PNJ et le zaap de sa carte. */
    void lookAround(CharacterId bot, int mapId, Instant now) {
        if (!watch.enabled() || inspected.getOrDefault(mapId, Instant.MIN).isAfter(now)) {
            return;
        }
        inspected.put(mapId, now.plus(BETWEEN_INSPECTIONS));
        for (BotInspector.Finding finding : inspector.inspect(bot)) {
            note(bot, BotAction.Kind.INSPECTION, finding.name(), finding.result());
            if (!finding.answered()) {
                report(bot, BotAnomaly.Kind.NO_ANSWER, finding.subject(),
                        finding.name() + " ne répond pas sur la carte " + mapId + " : " + finding.result());
            }
        }
    }

    void hear(CharacterId bot, FightNotification news) {
        if (watch.enabled()) {
            if (!bots.containsKey(bot)) {
                note(bot, BotAction.Kind.FIGHT, "", "déjà en combat");
            }
            Optional.ofNullable(bots.get(bot)).ifPresent(watched -> watched.fight.hear(news, clock.instant()));
        }
    }

    void checkFight(CharacterId bot, int mapId, Instant now) {
        Optional.ofNullable(bots.get(bot)).ifPresent(watched -> watched.fight.check(mapId, now));
    }

    /** Un sort peut manquer sa cible ; un sort qui n'a jamais rien fait est suspect. */
    void castSeen(CharacterId bot, int spellId, int level, boolean hadEffects) {
        synchronized (emptyCasts) {
            if (hadEffects) {
                workingSpells.add(spellId);
                emptyCasts.remove(spellId);
                return;
            }
            if (workingSpells.contains(spellId) || emptyCasts.merge(spellId, 1, Integer::sum) < EMPTY_CASTS) {
                return;
            }
            emptyCasts.remove(spellId);
        }
        report(bot, BotAnomaly.Kind.SPELL_WITHOUT_EFFECT, "spell:" + spellId, "Le sort " + spellId + " (niveau " + level
                + ") n'a eu aucun effet, " + EMPTY_CASTS + " fois de suite");
    }

    /** Certains monstres, comme ceux des avis de recherche, ne rapportent jamais d'expérience. */
    boolean givesExperience(Combatant.Monster own) {
        return combatData.findMonsterGrades(own.monster().id()).stream()
                .anyMatch(stats -> stats.grade() == own.grade() && stats.experience() > 0);
    }

    /** Un combat gagné sans rien apprendre n'est pas grave ; plusieurs contre les mêmes monstres, si. */
    void lessonSeen(CharacterId bot, String monsters, boolean lacksExperience) {
        synchronized (uselessFights) {
            if (!lacksExperience) {
                uselessFights.remove(monsters);
                return;
            }
            if (uselessFights.merge(monsters, 1, Integer::sum) < FIGHTS_WITHOUT_EXPERIENCE) {
                return;
            }
            uselessFights.remove(monsters);
        }
        report(bot, BotAnomaly.Kind.INCOHERENT_GAINS, "experience:" + monsters, "Contre " + monsters + ", "
                + FIGHTS_WITHOUT_EXPERIENCE + " victoires de suite sans un point d'expérience");
    }

    /** @param doing ce que faisait le serveur */
    public void failed(CharacterId bot, String doing, RuntimeException failure) {
        String place = placeOf(failure);
        String error = failure.getClass().getSimpleName();
        note(bot, BotAction.Kind.ERROR, doing, error + " : " + failure.getMessage());
        report(bot, BotAnomaly.Kind.SERVER_ERROR, "error:" + error + "@" + place,
                error + " dans " + place + " (" + doing + ") : " + failure.getMessage());
    }

    /** La méthode du serveur d'où part l'erreur, sans numéro de ligne : il change d'une version à l'autre. */
    private static String placeOf(Throwable failure) {
        Throwable cause = failure;
        for (int depth = 0; cause.getCause() != null && depth < DEEPEST_CAUSE; depth++) {
            cause = cause.getCause();
        }
        return Arrays.stream(cause.getStackTrace()).filter(frame -> frame.getClassName().startsWith(OWN_CODE)).findFirst()
                .map(frame -> frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "."
                        + frame.getMethodName()).orElse("?");
    }
}
