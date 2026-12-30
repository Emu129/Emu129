package fr.emu129.application.service.game;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntPredicate;

import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.EnterGameUseCase;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.IntroductionRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.scene.PlayerEnteredMap;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

public final class EnterGameService implements EnterGameUseCase {

    private final MapRepository maps;
    private final Inventories inventories;
    private final PresenceRegistry presence;
    private final DomainEventPublisher events;
    private final CharacterRepository characters;
    private final Function<Breed, MapPosition> fallbacks;
    private final Function<CharacterId, Optional<Title>> titleOf;
    private final Function<CharacterId, Optional<GuildIdentity>> guildOf;
    private volatile Function<CharacterId, Appearance> looks = characterId -> Appearance.NORMAL;
    private volatile IntPredicate closedMaps = mapId -> false;
    private volatile Function<CharacterId, MapPosition> refuges = characterId -> null;
    private final IntroductionRepository introductions;

    /**
     * @param fallback où ramener un personnage dont la carte n'existe plus (retirée de la base monde)
     */
    public EnterGameService(MapRepository maps, Inventories inventories, PresenceRegistry presence,
                            DomainEventPublisher events, CharacterRepository characters, MapPosition fallback) {
        this(maps, inventories, presence, events, characters, fallback, characterId -> Optional.empty(),
                characterId -> Optional.empty());
    }

    /** Sans introduction pour les nouveaux personnages. */
    public EnterGameService(MapRepository maps, Inventories inventories, PresenceRegistry presence,
                            DomainEventPublisher events, CharacterRepository characters,
                            MapPosition fallback, Function<CharacterId, Optional<Title>> titleOf,
                            Function<CharacterId, Optional<GuildIdentity>> guildOf) {
        this(maps, inventories, presence, events, characters, breed -> fallback, titleOf, guildOf,
                characterId -> false);
    }

    /**
     * @param fallbacks     où ramener, selon sa classe, un personnage dont la carte n'existe plus
     * @param titleOf       le titre qu'un personnage affiche en entrant
     * @param guildOf       la guilde d'un personnage, dont tous voient le blason
     * @param introductions personnages qui ont déjà vu l'introduction du jeu
     */
    public EnterGameService(MapRepository maps, Inventories inventories, PresenceRegistry presence,
                            DomainEventPublisher events, CharacterRepository characters,
                            Function<Breed, MapPosition> fallbacks,
                            Function<CharacterId, Optional<Title>> titleOf,
                            Function<CharacterId, Optional<GuildIdentity>> guildOf,
                            IntroductionRepository introductions) {
        this.introductions = Objects.requireNonNull(introductions, "introductions");
        this.guildOf = Objects.requireNonNull(guildOf, "guildOf");
        this.titleOf = Objects.requireNonNull(titleOf, "titleOf");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.fallbacks = Objects.requireNonNull(fallbacks, "fallbacks");
    }

    /** @param looksOf l'allure de chacun quand il entre en jeu : l'arme qu'il porte peut l'incarner */
    public void showLooksWith(Function<CharacterId, Appearance> looksOf) {
        looks = Objects.requireNonNull(looksOf, "looksOf");
    }

    /**
     * @param closed   les cartes fermées sur ce serveur
     * @param refugeOf où ramener un personnage qui s'est déconnecté sur l'une d'elles
     */
    public void closeMaps(IntPredicate closed, Function<CharacterId, MapPosition> refugeOf) {
        refuges = Objects.requireNonNull(refugeOf, "refugeOf");
        closedMaps = Objects.requireNonNull(closed, "closed");
    }

    @Override
    public EnterGameResult enterGame(PlayerCharacter savedCharacter, PlayerConnection connection,
                                     boolean gameMaster) {
        int savedMapId = savedCharacter.position().mapId();
        boolean closed = closedMaps.test(savedMapId);
        Optional<GameMap> savedMap = maps.findById(savedMapId);
        if (savedMap.isPresent() && !closed) {
            return enter(savedCharacter, savedMap.get(), connection, gameMaster);
        }
        MapPosition fallback = closed
                ? refuges.apply(savedCharacter.id())
                : fallbacks.apply(savedCharacter.breed());
        Optional<GameMap> startMap = maps.findById(fallback.mapId());
        if (startMap.isEmpty()) {
            return new EnterGameResult.MapNotFound(savedMapId);
        }
        characters.updatePosition(savedCharacter.id(), fallback);
        return enter(savedCharacter.movedTo(fallback), startMap.get(), connection, gameMaster);
    }

    @Override
    public Optional<GameEntry> resume(CharacterId characterId) {
        return presence.find(characterId)
                .filter(player -> !player.fighting())
                .flatMap(player -> maps.findById(player.mapId()).map(map -> {
                    Inventory inventory = inventories.of(characterId);
                    return new GameEntry(inventories.sheetOf(player.character(), inventory), map, inventory);
                }));
    }

    @Override
    public boolean introduce(CharacterId characterId) {
        return introductions.markShown(characterId);
    }

    private EnterGameResult enter(PlayerCharacter character, GameMap map, PlayerConnection connection,
                                  boolean gameMaster) {
        Inventory inventory = inventories.of(character.id());
        Optional<MountLook> mount = inventories.riddenMount(character.id()).map(MountLook::of);
        OnlinePlayer player = new OnlinePlayer(character, Orientation.DEFAULT, connection, Optional.empty(), gameMaster,
                inventory.accessories(), false, mount, looks.apply(character.id()),
                titleOf.apply(character.id()), guildOf.apply(character.id()));
        GameNotification appeared = new MapNotification.PlayerAppeared(player.toActor());
        presence.playersOn(map.id()).stream()
                .filter(other -> !other.character().id().equals(character.id()))
                .forEach(other -> other.connection().notify(appeared));
        presence.place(player);
        events.publish(new PlayerEnteredGame(character));
        events.publish(new PlayerEnteredMap(character, map));

        return new EnterGameResult.Entered(new GameEntry(inventories.sheetOf(character, inventory), map, inventory));
    }
}
