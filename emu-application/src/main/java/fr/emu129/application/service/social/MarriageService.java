package fr.emu129.application.service.social;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;

/**
 * Les mariages. Les deux fiancés se tiennent chacun sur une case devant le prêtre, l'alliance au doigt ; il demande son
 * accord à l'un, puis à l'autre. Mariés, ils peuvent se rejoindre d'une carte à l'autre et se suivre à la boussole.
 */
public final class MarriageService implements MarriageUseCase {

    static final int WEDDING_RING = 1501;
    /** Les deux cases devant l'autel. */
    static final Set<Integer> ALTAR_CELLS = Set.of(282, 297);
    /** En cartes, à vol d'oiseau. */
    static final int LONGEST_JOURNEY = 10;

    static final String TWO_NEEDED = "Pour vous marier, placez-vous tous les deux devant l'autel, un sur chaque case.";
    static final String RINGS_NEEDED = "Pour vous marier, portez chacun une alliance au doigt.";
    static final String ALREADY_MARRIED = "%s est déjà marié(e).";

    private final PresenceRegistry presence;
    private final CharacterRepository characters;
    private final MarriageRepository marriages;
    private final Inventories inventories;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    /** La cérémonie de chacun des deux fiancés. */
    private final Map<CharacterId, Ceremony> ceremonies = new HashMap<>();
    /** Ceux qui suivent leur conjoint à la boussole, et ce conjoint. */
    private final Map<CharacterId, CharacterId> followed = new HashMap<>();

    public MarriageService(PresenceRegistry presence, CharacterRepository characters, MarriageRepository marriages,
                           Inventories inventories, MapRepository maps, TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.marriages = Objects.requireNonNull(marriages, "marriages");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    public boolean isMarried(CharacterId characterId) {
        return marriages.findSpouse(characterId).isPresent();
    }

    // ------------------------------------------------------------------ devant le prêtre

    /** Le prêtre commence la cérémonie de ceux qui se tiennent devant l'autel, ou dit ce qui leur manque. */
    public synchronized void beginCeremony(CharacterId askerId, int priestActorId) {
        Optional<OnlinePlayer> asker = presence.find(askerId);
        if (asker.isEmpty()) {
            return;
        }
        List<OnlinePlayer> couple = atTheAltar(asker.get().mapId());
        Optional<String> obstacle = obstacleTo(couple, askerId);
        if (obstacle.isPresent()) {
            asker.get().connection().notify(new ChatNotification.Information(obstacle.get()));
            return;
        }
        OnlinePlayer other = couple.stream().filter(player -> !idOf(player).equals(askerId)).findFirst().orElseThrow();
        Ceremony ceremony = new Ceremony(asker.get().mapId(), priestActorId, askerId, idOf(other), false);
        ceremonies.put(askerId, ceremony);
        ceremonies.put(idOf(other), ceremony);
        ask(ceremony);
    }

    private Optional<String> obstacleTo(List<OnlinePlayer> couple, CharacterId askerId) {
        if (couple.size() != ALTAR_CELLS.size() || couple.stream().noneMatch(player -> idOf(player).equals(askerId))) {
            return Optional.of(TWO_NEEDED);
        }
        return couple.stream().filter(player -> isMarried(idOf(player))).findFirst()
                .map(player -> ALREADY_MARRIED.formatted(player.character().name().value()))
                .or(() -> couple.stream().allMatch(this::wearsRing) ? Optional.empty() : Optional.of(RINGS_NEEDED));
    }

    private List<OnlinePlayer> atTheAltar(int mapId) {
        return presence.playersOn(mapId).stream()
                .filter(player -> !player.fighting() && ALTAR_CELLS.contains(player.cellId())).toList();
    }

    private boolean wearsRing(OnlinePlayer player) {
        Inventory inventory = inventories.of(idOf(player));
        return List.of(EquipmentSlot.LEFT_RING, EquipmentSlot.RIGHT_RING).stream()
                .flatMap(slot -> inventory.equippedIn(slot).stream())
                .anyMatch(ring -> ring.template().id() == WEDDING_RING);
    }

    private void ask(Ceremony ceremony) {
        tellGuests(ceremony, new PartyNotification.MarriageAsked(ceremony.asked().value(),
                ceremony.other().value(), ceremony.priestActorId()));
    }

    @Override
    public synchronized void answerPriest(CharacterId characterId, boolean accepted) {
        Ceremony ceremony = ceremonies.get(characterId);
        if (ceremony == null || !ceremony.asked().equals(characterId)) {
            return;
        }
        List<OnlinePlayer> couple = atTheAltar(ceremony.mapId());
        boolean stillThere = List.of(ceremony.asked(), ceremony.other()).stream()
                .allMatch(id -> couple.stream().anyMatch(player -> idOf(player).equals(id)));
        if (!accepted || !stillThere || obstacleTo(couple, characterId).isPresent()) {
            conclude(ceremony, false);
        } else if (ceremony.otherAccepted()) {
            marriages.marry(ceremony.other(), ceremony.asked());
            conclude(ceremony, true);
        } else {
            Ceremony next = ceremony.askingTheOther();
            ceremonies.put(next.asked(), next);
            ceremonies.put(next.other(), next);
            ask(next);
        }
    }

    private void conclude(Ceremony ceremony, boolean married) {
        ceremonies.remove(ceremony.asked());
        ceremonies.remove(ceremony.other());
        tellGuests(ceremony, new PartyNotification.MarriageConcluded(ceremony.other().value(),
                ceremony.asked().value(), ceremony.priestActorId(), married));
    }

    private void tellGuests(Ceremony ceremony, GameNotification notification) {
        presence.playersOn(ceremony.mapId()).stream().filter(guest -> !guest.fighting())
                .forEach(guest -> guest.connection().notify(notification));
    }

    /** Défait son mariage, que son conjoint soit en jeu ou non. */
    public synchronized void divorce(CharacterId characterId) {
        marriages.findSpouse(characterId).ifPresent(spouseId -> {
            marriages.divorce(characterId);
            tellDivorced(characterId, spouseId);
            tellDivorced(spouseId, characterId);
        });
    }

    private void tellDivorced(CharacterId characterId, CharacterId formerSpouse) {
        stopFollowing(characterId);
        characters.findById(formerSpouse).ifPresent(former ->
                notify(characterId, new PartyNotification.Divorced(former.name().value())));
    }

    // ------------------------------------------------------------------ se retrouver

    @Override
    public synchronized Optional<Spouse> spouseOf(CharacterId characterId) {
        return marriages.findSpouse(characterId).flatMap(spouseId -> {
            Optional<OnlinePlayer> online = presence.find(spouseId);
            return online.map(OnlinePlayer::character).or(() -> characters.findById(spouseId))
                    .map(spouse -> new Spouse(spouse,
                            online.map(player -> new Presence(player.mapId(), player.fighting())),
                            followed.containsKey(characterId)));
        });
    }

    @Override
    public Joining joinSpouse(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        Optional<Spouse> spouse = spouseOf(characterId);
        if (player.isEmpty() || spouse.isEmpty()) {
            return new Joining.NotMarried();
        }
        Gender gender = spouse.get().character().gender();
        Optional<OnlinePlayer> online = presence.find(spouse.get().character().id());
        if (online.isEmpty()) {
            return new Joining.SpouseAway(gender);
        }
        if (isOverloaded(player.get())) {
            return new Joining.Overloaded();
        }
        if (!canTravel(player.get()) || !canTravel(online.get()) || player.get().mapId() == online.get().mapId()
                || !isNear(player.get().mapId(), online.get().mapId())
                || !(teleport.teleport(characterId, online.get().mapId(), OptionalInt.of(online.get().cellId()))
                        instanceof TeleportResult.Teleported teleported)) {
            return new Joining.Impossible(gender);
        }
        notify(characterId, new MapNotification.TeleportedAway(characterId, teleported.map()));
        return new Joining.Joined();
    }

    private boolean isOverloaded(OnlinePlayer player) {
        Inventory inventory = inventories.of(idOf(player));
        return inventory.usedPods() > Characteristics.of(player.character(),
                inventories.bonusOf(idOf(player), inventory)).maxPods();
    }

    private boolean canTravel(OnlinePlayer player) {
        return !player.fighting() && player.character().energy().isAlive()
                && maps.findCapabilities(player.mapId()).allowsTeleport();
    }

    /** Les coordonnées ne se comparent qu'au sein d'un même continent. */
    private boolean isNear(int mapId, int otherMapId) {
        Optional<MapPlace> from = maps.findPlace(mapId);
        Optional<MapPlace> to = maps.findPlace(otherMapId);
        if (from.isEmpty() || to.isEmpty() || !from.get().superArea().equals(to.get().superArea())) {
            return false;
        }
        MapCoordinates start = from.get().map().coordinates();
        MapCoordinates end = to.get().map().coordinates();
        return Math.hypot(start.x() - end.x(), start.y() - end.y()) <= LONGEST_JOURNEY;
    }

    @Override
    public synchronized void followSpouse(CharacterId characterId, boolean following) {
        if (!following) {
            stopFollowing(characterId);
            return;
        }
        marriages.findSpouse(characterId).ifPresent(spouseId -> positionOf(spouseId).ifPresent(position -> {
            followed.put(characterId, spouseId);
            notify(characterId, new PartyNotification.CompassPointed(position));
        }));
    }

    private void stopFollowing(CharacterId characterId) {
        if (followed.remove(characterId) != null) {
            notify(characterId, new PartyNotification.CompassCleared());
        }
    }

    @Override
    public synchronized void arrived(CharacterId characterId) {
        followed.forEach((follower, spouse) -> {
            if (spouse.equals(characterId)) {
                positionOf(characterId).ifPresent(position ->
                        notify(follower, new PartyNotification.CompassPointed(position)));
            }
        });
    }

    @Override
    public synchronized void leaveGame(CharacterId characterId) {
        Ceremony ceremony = ceremonies.get(characterId);
        if (ceremony != null) {
            conclude(ceremony, false);
        }
        followed.remove(characterId);
        List.copyOf(followed.keySet()).stream().filter(follower -> followed.get(follower).equals(characterId))
                .forEach(this::stopFollowing);
    }

    private Optional<MapCoordinates> positionOf(CharacterId id) {
        return presence.find(id).flatMap(player -> maps.findById(player.mapId())).map(GameMap::coordinates);
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }

    private static CharacterId idOf(OnlinePlayer player) {
        return player.character().id();
    }

    /**
     * @param asked         celui dont le prêtre attend la réponse
     * @param otherAccepted vrai si l'autre a déjà dit oui
     */
    private record Ceremony(int mapId, int priestActorId, CharacterId asked, CharacterId other,
                            boolean otherAccepted) {

        Ceremony askingTheOther() {
            return new Ceremony(mapId, priestActorId, other, asked, true);
        }
    }
}
