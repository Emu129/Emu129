package fr.emu129.application.service.house;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildDirectory.Membership;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.world.Scenery;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.house.GuildShare;
import fr.emu129.domain.house.HouseRight;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.house.OwnedHouse;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.MapCoordinates;

/**
 * Les maisons de guilde, comme en 1.29.1 : un propriétaire partage la sienne depuis l'intérieur et choisit ce que sa
 * guilde peut y faire, une maison par tranche de dix niveaux de la guilde. Le partage cesse quand il quitte la guilde ou
 * vend la maison. Partage le verrou de {@link HouseService}.
 */
public final class GuildHouseService implements GuildHouseUseCase {

    private final HouseService service;
    private final HouseRepository houses;
    private final OwnedHouseRepository owned;
    private final GuildDirectory guilds;
    private final GuildTravel travel;
    private final MapRepository maps;
    private final Scenery scenery;

    public GuildHouseService(HouseService service, HouseRepository houses, OwnedHouseRepository owned,
                             GuildDirectory guilds, GuildTravel travel, MapRepository maps, Scenery scenery) {
        this.service = Objects.requireNonNull(service, "service");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.owned = Objects.requireNonNull(owned, "owned");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.travel = Objects.requireNonNull(travel, "travel");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.scenery = Objects.requireNonNull(scenery, "scenery");
    }

    // ------------------------------------------------------------------ partager

    /** Sa maison, s'il s'y trouve. */
    private Optional<OwnedHouse> houseAround(OnlinePlayer player) {
        return houses.findByRoom(player.mapId()).flatMap(room -> service.ownHouse(player, room.id()));
    }

    @Override
    public void showShare(CharacterId characterId) {
        synchronized (service) {
            service.freePlayer(characterId)
                    .ifPresent(player -> houseAround(player).ifPresent(house -> show(player, house)));
        }
    }

    private void show(OnlinePlayer player, OwnedHouse house) {
        HouseService.tell(player, new HouseEvent.GuildShareShown(house.houseId(),
                house.share().flatMap(share -> guilds.find(share.guildId())).map(Guild::identity),
                house.share().map(GuildShare::rights).orElse(HouseRights.NONE)));
    }

    @Override
    public void share(CharacterId characterId) {
        synchronized (service) {
            Optional<OnlinePlayer> player = service.freePlayer(characterId);
            Optional<OwnedHouse> house = player.flatMap(this::houseAround);
            if (house.isEmpty()) {
                return;
            }
            Optional<HouseEvent> refusal = house.get().share().isPresent() ? Optional.empty()
                    : sharingRefusal(guilds.membershipOf(characterId));
            if (refusal.isPresent()) {
                HouseService.tell(player.get(), refusal.get());
            } else if (house.get().share().isEmpty()) {
                owned.save(house.get().withShare(guilds.guildOf(characterId)
                        .map(guild -> new GuildShare(guild, HouseRights.NONE))));
            }
            // Même refusée, la demande a déjà coché la case de la fenêtre : elle reprend le vrai état.
            show(player.get(), owned.find(house.get().houseId()).orElseThrow());
        }
    }

    private Optional<HouseEvent> sharingRefusal(Optional<Membership> membership) {
        if (membership.filter(Membership::valid).isEmpty()) {
            return Optional.of(new HouseEvent.GuildRequired());
        }
        return owned.findSharedWith(membership.get().guild().id()).size()
                >= Guild.maxHousesAt(membership.get().level())
                ? Optional.of(new HouseEvent.GuildHouseLimitReached()) : Optional.empty();
    }

    @Override
    public void unshare(CharacterId characterId) {
        change(characterId, house -> house.withShare(Optional.empty()));
    }

    @Override
    public void grant(CharacterId characterId, HouseRights rights) {
        change(characterId, house -> house.withShare(
                house.share().map(share -> new GuildShare(share.guildId(), rights))));
    }

    private void change(CharacterId characterId, UnaryOperator<OwnedHouse> change) {
        synchronized (service) {
            service.freePlayer(characterId).ifPresent(player -> houseAround(player).map(change).ifPresent(house -> {
                owned.save(house);
                show(player, house);
                service.refreshSign(house.houseId());
            }));
        }
    }

    // ------------------------------------------------------------------ la vie de la guilde

    /** La guilde va disparaître : plus aucune maison n'est partagée avec elle. */
    public void release(Guild guild) {
        synchronized (service) {
            owned.findSharedWith(guild.id()).forEach(this::endShare);
        }
    }

    /** Il n'est plus de cette guilde : sa maison non plus, si aucun autre personnage de son compte n'en est. */
    public void leaveGuild(GuildId guild) {
        synchronized (service) {
            owned.findSharedWith(guild).stream().filter(house -> !guilds.includes(guild, house.owner()))
                    .forEach(this::endShare);
        }
    }

    private void endShare(OwnedHouse house) {
        owned.save(house.withShare(Optional.empty()));
        service.refreshSign(house.houseId());
    }

    @Override
    public List<GuildHouse> housesOf(CharacterId characterId) {
        synchronized (service) {
            return guilds.guildOf(characterId).stream().flatMap(guild -> owned.findSharedWith(guild).stream())
                    .map(house -> new GuildHouse(house.houseId(), service.nameOf(house.owner()),
                            houses.findDoors(house.houseId()).stream().findFirst()
                                    .flatMap(door -> maps.findById(door.door().mapId())).map(GameMap::coordinates)
                                    .orElse(MapCoordinates.UNKNOWN),
                            scenery.workshopSkillsOn(houses.findRooms(house.houseId())),
                            house.share().orElseThrow().rights()))
                    .toList();
        }
    }

    @Override
    public void travel(CharacterId characterId, int houseId) {
        synchronized (service) {
            Optional<OnlinePlayer> player = service.freePlayer(characterId);
            if (player.isEmpty()) {
                return;
            }
            Optional<OwnedHouse> house = owned.find(houseId)
                    .filter(found -> found.isSharedWith(guilds.guildOf(characterId)));
            Optional<MapPosition> inside = houses.findDoors(houseId).stream().map(HouseDoor::inside)
                    .flatMap(Optional::stream).findFirst();
            if (house.isEmpty()) {
                HouseService.tell(player.get(), new HouseEvent.GuildRequired());
            } else if (!house.get().allows(HouseRight.TELEPORT)
                    && service.ownHouse(player.get(), houseId).isEmpty()) {
                HouseService.tell(player.get(), new HouseEvent.TravelForbidden());
            } else if (inside.isPresent()
                    && !travel.travel(characterId, GuildTravel.HOUSE_POTION, inside.get())) {
                HouseService.tell(player.get(), new HouseEvent.OutOfHousePotion());
            }
        }
    }
}
