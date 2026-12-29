package fr.emu129.application.service.inventory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;

/**
 * Un joueur appelle son groupe sur sa carte. On n'appelle ni depuis un donjon, ni depuis un lieu à part, et l'on n'en sort
 * personne ; un membre en combat, occupé ou trop loin reste où il est.
 */
public final class PartyRallies {

    /** L'île des Wabbits, celle de Moon et la prison. */
    private static final Set<Integer> SECLUDED_AREAS = Set.of(1, 2, 3);

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    private final Function<CharacterId, List<CharacterId>> partyOf;
    private final Predicate<CharacterId> busy;
    private final IntPredicate inDungeon;
    private final Clock clock;
    private final Map<CharacterId, Instant> lastCalls = new ConcurrentHashMap<>();

    /**
     * @param partyOf   les membres du groupe d'un joueur, lui compris ; vide s'il n'en a pas
     * @param busy      ce joueur est à une table d'échange, un coffre, un atelier…
     * @param inDungeon cette carte est dans un donjon
     */
    public PartyRallies(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                        Function<CharacterId, List<CharacterId>> partyOf, Predicate<CharacterId> busy,
                        IntPredicate inDungeon, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.partyOf = Objects.requireNonNull(partyOf, "partyOf");
        this.busy = Objects.requireNonNull(busy, "busy");
        this.inDungeon = Objects.requireNonNull(inDungeon, "inDungeon");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Peut-on appeler son groupe sur cette carte, et la quitter pour le rejoindre ? */
    boolean isOpen(int mapId) {
        return maps.findCapabilities(mapId).allowsTeleport() && !inDungeon.test(mapId)
                && maps.findAreaId(mapId).stream().noneMatch(SECLUDED_AREAS::contains);
    }

    /** Ceux que cet appel ferait venir ; vide s'il ne sert à rien, et le joueur sait pourquoi. */
    List<OnlinePlayer> answering(OnlinePlayer caller, UseAction.RallyParty call) {
        CharacterId id = caller.character().id();
        Instant last = lastCalls.get(id);
        if (last != null) {
            Duration left = Duration.between(clock.instant(), last.plusSeconds(call.delay()));
            if (left.isPositive()) {
                tell(caller, "Reprends ton souffle : tu pourras appeler ton groupe dans " + left.plusMillis(999).toSeconds()
                        + " secondes.");
                return List.of();
            }
        }
        List<OnlinePlayer> away = partyOf.apply(id).stream().flatMap(member -> presence.find(member).stream())
                .filter(member -> member.mapId() != caller.mapId()).toList();
        List<OnlinePlayer> near = away.stream().filter(member -> isNear(caller, member, call.distance())).toList();
        if (near.size() < away.size()) {
            tell(caller, "Trop loin pour entendre ton appel : " + names(away.stream()
                    .filter(member -> !near.contains(member)).toList()) + ".");
        }
        List<OnlinePlayer> answering = near.stream().filter(this::isFree).toList();
        if (answering.size() < near.size()) {
            tell(caller, "Ne peut pas te rejoindre maintenant : " + names(near.stream()
                    .filter(member -> !answering.contains(member)).toList()) + ".");
        }
        if (away.isEmpty()) {
            tell(caller, "Aucun membre de ton groupe n'est à appeler.");
        }
        return answering;
    }

    void bring(OnlinePlayer caller, List<OnlinePlayer> members) {
        lastCalls.put(caller.character().id(), clock.instant());
        MapPosition place = caller.character().position();
        members.forEach(member -> {
            if (teleport.teleport(member.character().id(), place.mapId(), OptionalInt.of(place.cellId()))
                    instanceof TeleportResult.Teleported teleported) {
                member.connection().notify(new MapNotification.TeleportedAway(member.character().id(), teleported.map()));
                tell(member, caller.character().name().value() + " a soufflé dans sa corne : tu l'as rejoint.");
            }
        });
    }

    private boolean isFree(OnlinePlayer member) {
        return !member.fighting() && member.character().energy().isAlive() && !busy.test(member.character().id())
                && isOpen(member.mapId());
    }

    /** Sur le même continent, à moins de tant de cartes. */
    private boolean isNear(OnlinePlayer caller, OnlinePlayer member, int distance) {
        Optional<MapPlace> here = maps.findPlace(caller.mapId());
        Optional<MapPlace> there = maps.findPlace(member.mapId());
        if (here.isEmpty() || there.isEmpty() || !here.get().superArea().equals(there.get().superArea())) {
            return false;
        }
        MapCoordinates from = here.get().map().coordinates();
        MapCoordinates to = there.get().map().coordinates();
        return Math.abs(from.x() - to.x()) + Math.abs(from.y() - to.y()) < distance;
    }

    private static String names(List<OnlinePlayer> players) {
        return String.join(", ", players.stream().map(player -> player.character().name().value()).toList());
    }

    private static void tell(OnlinePlayer player, String text) {
        player.connection().notify(new ChatNotification.Information(text));
    }
}
