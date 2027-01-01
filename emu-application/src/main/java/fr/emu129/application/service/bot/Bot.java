package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;

import fr.emu129.application.service.bot.BotTerritories.Exit;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.CharacterId;

/** Un bot en jeu, et où il en est. Seul le battement du moteur y touche. */
final class Bot {

    /** Départs ratés d'affilée avant de renoncer à trouver la sortie. */
    private static final int LOST_AFTER = 10;

    private final CharacterId id;
    private final String name;
    private final BotConnection connection;
    private final BotZone zone;
    private final BotActivity activity;
    private final Instant leavesAt;
    private Instant nextActionAt;
    private Optional<Walk> walk = Optional.empty();
    private int mapsToCross;
    private OptionalInt previousMap = OptionalInt.empty();
    private int failedDepartures;
    private Optional<Reply> reply = Optional.empty();
    /** Quand il se dira prêt ; vide hors combat. */
    private Optional<Instant> readyAt = Optional.empty();
    private boolean helping;
    private boolean resting;
    private boolean standing;
    private Instant nextMarketAt = Instant.MAX;
    private Optional<Help> plannedHelp = Optional.empty();
    /** Les combats auxquels il a pensé, qu'il y soit allé ou non. */
    private final Set<BotCombats.Call> heard = new HashSet<>();
    private boolean released;
    private Optional<Rescue> rescue = Optional.empty();
    /** La carte où il a repéré des monstres à sa mesure. */
    private OptionalInt huntingGround = OptionalInt.empty();
    /** Le joueur qui l'a appelé. */
    private Optional<Escort> escort = Optional.empty();
    /** Celui qu'il suit de carte en carte. */
    private Optional<CharacterId> leader = Optional.empty();
    /** Sa visite à la tour de la saison. */
    private Optional<Climb> climb = Optional.empty();
    private final Set<CharacterId> correspondents = new HashSet<>();
    private final Deque<Answer> answers = new ArrayDeque<>();

    Bot(CharacterId id, String name, BotConnection connection, BotZone zone, BotActivity activity, Instant leavesAt,
        Instant nextActionAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.connection = Objects.requireNonNull(connection, "connection");
        this.zone = Objects.requireNonNull(zone, "zone");
        this.activity = Objects.requireNonNull(activity, "activity");
        this.leavesAt = Objects.requireNonNull(leavesAt, "leavesAt");
        this.nextActionAt = Objects.requireNonNull(nextActionAt, "nextActionAt");
    }

    /**
     * @param exit     le bord où mène ce chemin, si c'est pour changer de carte
     * @param purpose  ce qu'il fera en arrivant
     */
    record Walk(Instant arrivesAt, Optional<Exit> exit, Consumer<Instant> purpose) {

        Walk(Instant arrivesAt, Optional<Exit> exit) {
            this(arrivesAt, exit, arrival -> {
            });
        }

        static Walk then(Instant arrivesAt, Consumer<Instant> purpose) {
            return new Walk(arrivesAt, Optional.empty(), purpose);
        }
    }

    /** Le coup de main qu'il va donner. */
    record Help(Instant at, BotCombats.Call call) {
    }

    /**
     * @param arrived il l'a déjà rejoint une fois
     * @param grouped il est dans son groupe, et le suit jusque dans les donjons
     */
    record Escort(CharacterId player, Instant until, boolean arrived, boolean grouped) {

        Escort onceArrived() {
            return new Escort(player, until, true, grouped);
        }

        Escort lasting(Instant longer) {
            return new Escort(player, longer, arrived, grouped);
        }
    }

    /** Un joueur demande de l'aide sur cette carte : il y va. */
    record Rescue(int fightId, int mapId, Instant until) {
    }

    /**
     * Sa visite à la tour.
     *
     * @param floor   l'étage où il est ; vide tant qu'il n'y est pas entré
     * @param since   depuis quand il y attend un combat
     * @param defeats combats perdus d'affilée
     */
    record Climb(Instant until, OptionalInt floor, Instant since, int defeats) {

        Climb at(int reached, Instant now) {
            return new Climb(until, OptionalInt.of(reached), now, floor.equals(OptionalInt.of(reached)) ? defeats : 0);
        }

        Climb waitingFrom(Instant now) {
            return new Climb(until, floor, now, defeats);
        }

        Climb afterDefeat() {
            return new Climb(until, floor, since, defeats + 1);
        }
    }

    /** Ce qu'il va répondre à un joueur, le temps de taper. */
    record Answer(Instant at, CharacterId to) {
    }

    /** Ce qu'on lui propose, et quand il répondra, le temps de lire. */
    record Reply(Instant at, List<BotConnection.Request> requests) {
    }

    CharacterId id() {
        return id;
    }

    String name() {
        return name;
    }

    BotConnection connection() {
        return connection;
    }

    BotZone zone() {
        return zone;
    }

    BotActivity activity() {
        return activity;
    }

    boolean isDueToLeave(Instant now) {
        return released || escort.isEmpty() && !now.isBefore(leavesAt);
    }

    boolean isReady(Instant now) {
        return walk.isEmpty() && !now.isBefore(nextActionAt);
    }

    void waitUntil(Instant instant) {
        nextActionAt = instant;
    }

    Optional<Walk> walk() {
        return walk;
    }

    void walking(Walk started) {
        walk = Optional.of(started);
    }

    void stopped() {
        walk = Optional.empty();
    }

    /** Il part pour un trajet de plusieurs cartes. */
    void travel(int maps) {
        mapsToCross = maps;
    }

    boolean isTravelling() {
        return mapsToCross > 0;
    }

    void crossedFrom(int mapId) {
        previousMap = OptionalInt.of(mapId);
        mapsToCross = Math.max(0, mapsToCross - 1);
    }

    OptionalInt previousMap() {
        return previousMap;
    }

    /** Aucune sortie de cette carte n'est à sa portée. */
    void lost() {
        failedDepartures++;
    }

    void found() {
        failedDepartures = 0;
    }

    boolean isLost() {
        return failedDepartures >= LOST_AFTER;
    }

    Optional<Reply> reply() {
        return reply;
    }

    void replyLater(Reply planned) {
        reply = Optional.of(planned);
    }

    void replied() {
        reply = Optional.empty();
    }

    /** @return si c'est la première fois que ce joueur lui écrit */
    boolean meets(CharacterId player) {
        return correspondents.add(player);
    }

    void answerLater(Answer answer) {
        answers.addLast(answer);
    }

    /** La plus ancienne réponse prête à partir. */
    Optional<Answer> takeAnswer(Instant now) {
        return Optional.ofNullable(answers.peekFirst()).filter(answer -> !now.isBefore(answer.at()))
                .map(ready -> answers.removeFirst());
    }

    Optional<Instant> readyAt() {
        return readyAt;
    }

    void fighting(Instant ready) {
        readyAt = Optional.of(ready);
    }

    boolean wasFighting() {
        return readyAt.isPresent();
    }

    /** Il se bat aux côtés d'un autre, dans le combat de celui-ci. */
    boolean isHelping() {
        return helping;
    }

    /** De retour sur la carte. */
    void fightOver() {
        readyAt = Optional.empty();
        helping = false;
        rescue = Optional.empty();
        plannedHelp = Optional.empty();
        walk = Optional.empty();
        mapsToCross = 0;
    }

    /** Il tient son étal : il n'est plus parmi les joueurs de la carte. */
    boolean isStanding() {
        return standing;
    }

    void keepsStall() {
        standing = true;
    }

    boolean isResting() {
        return resting;
    }

    void resting(boolean seated) {
        resting = seated;
    }

    boolean isMarketDay(Instant now) {
        return !now.isBefore(nextMarketAt);
    }

    void nextMarketAt(Instant next) {
        nextMarketAt = next;
    }

    boolean hasHeard(BotCombats.Call call) {
        return heard.contains(call);
    }

    void heard(BotCombats.Call call) {
        heard.add(call);
    }

    Optional<Escort> escort() {
        return escort;
    }

    /** Celui qu'on renvoie n'a plus rien à faire là : il se déconnecte. */
    void accompany(Optional<Escort> called) {
        released = escort.isPresent() && called.isEmpty();
        escort = called;
        rescue = Optional.empty();
        plannedHelp = Optional.empty();
        leader = Optional.empty();
        huntingGround = OptionalInt.empty();
        climb = Optional.empty();
    }

    Optional<Climb> climb() {
        return climb;
    }

    void climbs(Optional<Climb> visit) {
        climb = visit;
    }

    boolean isReleased() {
        return released;
    }

    Optional<Rescue> rescue() {
        return rescue;
    }

    void rescues(Optional<Rescue> asked) {
        rescue = asked;
    }

    OptionalInt huntingGround() {
        return huntingGround;
    }

    void huntsOn(OptionalInt mapId) {
        huntingGround = mapId;
    }

    Optional<CharacterId> leader() {
        return leader;
    }

    void follow(Optional<CharacterId> bot) {
        leader = bot;
    }

    Optional<Help> plannedHelp() {
        return plannedHelp;
    }

    void helpLater(Help planned) {
        plannedHelp = Optional.of(planned);
    }

    void helped(boolean joined) {
        plannedHelp = Optional.empty();
        helping = joined;
    }
}
