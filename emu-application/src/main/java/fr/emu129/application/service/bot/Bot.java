package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.service.bot.BotTerritories.Exit;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.CharacterId;

/** Un bot en jeu, et où il en est. Seul le battement du moteur y touche. */
final class Bot {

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
    private Optional<Refusal> refusal = Optional.empty();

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

    /** @param exit le bord où mène ce chemin, si c'est pour changer de carte */
    record Walk(Instant arrivesAt, Optional<Exit> exit) {
    }

    /** Ce qu'il va décliner, le temps de lire. */
    record Refusal(Instant at, List<BotConnection.Request> requests) {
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
        return !now.isBefore(leavesAt);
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

    Optional<Refusal> refusal() {
        return refusal;
    }

    void refuseLater(Refusal planned) {
        refusal = Optional.of(planned);
    }

    void refused() {
        refusal = Optional.empty();
    }
}
