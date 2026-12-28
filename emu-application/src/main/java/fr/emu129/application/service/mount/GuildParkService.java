package fr.emu129.application.service.mount;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.mount.GuildParkUseCase;
import fr.emu129.application.port.in.mount.MountUseCase.ParkView;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.EstatePayments;
import fr.emu129.application.service.guild.GuildDirectory.Membership;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;

/**
 * Les enclos des guildes, comme en 1.29.1 : le meneur achète à la barrière un enclos sans propriétaire ou mis en vente,
 * un par tranche de dix niveaux de sa guilde, et le revend ; le prix va sur son compte en banque. Ce que chacun y fait
 * dépend de ses droits, voir {@link ParkAccess}.
 *
 * <p>Deux joueurs achètent depuis deux connexions, donc deux fils d'exécution : tout passe par un verrou, pris avant
 * celui de {@link MountService}.
 */
public final class GuildParkService implements GuildParkUseCase {

    static final int BUY = 176;
    static final int SELL = 177;
    static final int CHANGE_PRICE = 178;

    private final PresenceRegistry presence;
    private final MountCatalog catalog;
    private final OwnedParkRepository owned;
    private final GuildDirectory guilds;
    private final MountService mounts;
    private final EstatePayments payments;
    private final GuildTravel travel;
    /** La carte de l'enclos dont chacun a la fenêtre de vente ouverte. */
    private final Map<CharacterId, Integer> openSales = new HashMap<>();

    public GuildParkService(PresenceRegistry presence, MountCatalog catalog, OwnedParkRepository owned,
                            GuildDirectory guilds, MountService mounts, EstatePayments payments, GuildTravel travel) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.owned = Objects.requireNonNull(owned, "owned");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.travel = Objects.requireNonNull(travel, "travel");
    }

    // ------------------------------------------------------------------ ce que chacun voit

    @Override
    public synchronized void welcome(CharacterId characterId) {
        presence.find(characterId).ifPresent(player -> owned.takeSaleNotices(player.character().accountId())
                .forEach(sale -> tell(player, new MountNotice.ParkSold(sale))));
    }

    @Override
    public synchronized Optional<ParkSign> signHere(CharacterId characterId) {
        return presence.find(characterId).flatMap(player -> catalog.findPark(player.mapId())).map(this::signOf);
    }

    private ParkSign signOf(MountPark park) {
        Optional<OwnedPark> ownership = owned.find(park.mapId());
        return new ParkSign(park, ownership.map(OwnedPark::guildId).flatMap(guilds::find).map(Guild::identity),
                priceOf(park, ownership));
    }

    /** Ce que coûte l'enclos en ce moment ; 0 s'il n'est pas à vendre. */
    private static long priceOf(MountPark park, Optional<OwnedPark> ownership) {
        return ownership.map(OwnedPark::salePrice).orElse(park.price());
    }

    private void refreshSign(MountPark park) {
        MountNotice sign = new MountNotice.ParkSignShown(signOf(park));
        presence.playersOn(park.mapId()).forEach(player -> tell(player, sign));
    }

    @Override
    public synchronized List<GuildPark> parksOf(CharacterId characterId) {
        return guilds.guildOf(characterId).stream().flatMap(guild -> owned.findByGuild(guild).stream())
                .flatMap(park -> catalog.findPark(park.mapId()).stream())
                .map(park -> {
                    ParkView view = mounts.lookAt(park);
                    return new GuildPark(park, view.mounts(), view.objects().size());
                }).toList();
    }

    // ------------------------------------------------------------------ achat et vente

    @Override
    public boolean handles(int skillId) {
        return skillId == BUY || skillId == SELL || skillId == CHANGE_PRICE;
    }

    @Override
    public synchronized void use(CharacterId characterId, int skillId) {
        Optional<OnlinePlayer> player = freePlayer(characterId);
        Optional<MountPark> here = player.flatMap(found -> catalog.findPark(found.mapId()));
        if (here.isEmpty()) {
            return;
        }
        MountPark park = here.get();
        Optional<OwnedPark> ownership = owned.find(park.mapId());
        Optional<MountMessage> refusal = skillId == BUY ? buyingRefusal(characterId, park, ownership)
                : sellingRefusal(characterId, park, ownership);
        if (refusal.isPresent()) {
            tell(player.get(), new MountNotice.Told(refusal.get()));
            return;
        }
        openSales.put(characterId, park.mapId());
        long asked = priceOf(park, ownership);
        tell(player.get(), new MountNotice.ParkSaleOpened(park.mapId(), asked > 0 ? asked : park.price()));
    }

    private Optional<MountMessage> buyingRefusal(CharacterId buyer, MountPark park, Optional<OwnedPark> ownership) {
        Optional<Membership> membership = guilds.membershipOf(buyer);
        if (park.isPublic()) {
            return Optional.of(MountMessage.PUBLIC_PARK_NOT_BOUGHT);
        }
        if (membership.isEmpty()) {
            return Optional.of(MountMessage.GUILD_REQUIRED);
        }
        GuildId guild = membership.get().guild().id();
        if (priceOf(park, ownership) == 0 || ownership.filter(owner -> owner.guildId().equals(guild)).isPresent()) {
            return Optional.of(MountMessage.PARK_NOT_FOR_SALE);
        }
        if (!membership.get().member().isLeader()) {
            return Optional.of(MountMessage.LEADER_BUYS);
        }
        return owned.findByGuild(guild).size() >= Guild.maxParksAt(membership.get().level())
                ? Optional.of(MountMessage.PARK_LIMIT) : Optional.empty();
    }

    private Optional<MountMessage> sellingRefusal(CharacterId seller, MountPark park, Optional<OwnedPark> ownership) {
        if (park.isPublic()) {
            return Optional.of(MountMessage.PUBLIC_PARK_NOT_SOLD);
        }
        Optional<Membership> membership = guilds.membershipOf(seller).filter(found -> ownership
                .filter(owner -> owner.guildId().equals(found.guild().id())).isPresent());
        if (membership.isEmpty()) {
            return Optional.of(MountMessage.PARK_NOT_YOURS_TO_SELL);
        }
        return membership.get().member().isLeader() ? Optional.empty() : Optional.of(MountMessage.MISSING_RIGHT);
    }

    @Override
    public synchronized void buy(CharacterId characterId, long price) {
        closeOpenSale(characterId).ifPresent(park -> {
            OnlinePlayer buyer = presence.find(characterId).orElseThrow();
            Optional<OwnedPark> former = owned.find(park.mapId());
            Optional<MountMessage> refusal = buyingRefusal(characterId, park, former);
            if (refusal.isPresent()) {
                tell(buyer, new MountNotice.Told(refusal.get()));
            } else if (priceOf(park, former) != price) {
                buyer.connection().notify(new ChatNotification.Information(
                        "Le prix de cet enclos vient de changer : il est maintenant de " + priceOf(park, former)
                                + " kamas."));
            } else {
                buy(buyer, park, price, former.map(OwnedPark::guildId));
            }
        });
    }

    private void buy(OnlinePlayer buyer, MountPark park, long price, Optional<GuildId> former) {
        Guild guild = guilds.membershipOf(buyer.character().id()).orElseThrow().guild();
        Optional<AccountId> seller = former.flatMap(guilds::leaderOf).map(PlayerCharacter::accountId);
        Optional<OnlinePlayer> present = seller.flatMap(this::findOnline);
        ParkSale sale = new ParkSale(price, guild.name().value());
        if (!payments.settle(buyer.character().id(), price, seller, () -> {
            owned.save(new OwnedPark(park.mapId(), guild.id(), 0));
            if (present.isEmpty()) {
                seller.ifPresent(absent -> owned.addSaleNotice(absent, sale));
            }
        })) {
            tell(buyer, new MountNotice.Told(MountMessage.NOT_ENOUGH_KAMAS));
            return;
        }
        mounts.empty(park);
        present.ifPresent(player -> tell(player, new MountNotice.ParkSold(sale)));
        refreshSign(park);
    }

    @Override
    public synchronized void setPrice(CharacterId characterId, long price) {
        closeOpenSale(characterId).ifPresent(park -> {
            OnlinePlayer seller = presence.find(characterId).orElseThrow();
            Optional<OwnedPark> ownership = owned.find(park.mapId());
            Optional<MountMessage> refusal = sellingRefusal(characterId, park, ownership);
            if (refusal.isPresent()) {
                tell(seller, new MountNotice.Told(refusal.get()));
            } else if (price < 0 || price > OwnedPark.MAX_SALE_PRICE) {
                seller.connection().notify(new ChatNotification.Information(
                        "Un enclos se vend " + OwnedPark.MAX_SALE_PRICE + " kamas au plus."));
            } else {
                owned.save(ownership.orElseThrow().withSalePrice(price));
                refreshSign(park);
            }
        });
    }

    /** Referme la fenêtre de vente ; l'enclos, si le joueur est encore devant. */
    private Optional<MountPark> closeOpenSale(CharacterId characterId) {
        Integer mapId = openSales.get(characterId);
        closeSaleWindow(characterId);
        return freePlayer(characterId).filter(player -> mapId != null && player.mapId() == mapId)
                .flatMap(player -> catalog.findPark(player.mapId()));
    }

    @Override
    public synchronized void closeSaleWindow(CharacterId characterId) {
        openSales.remove(characterId);
        presence.find(characterId).ifPresent(player -> tell(player, new MountNotice.ParkSaleClosed()));
    }

    // ------------------------------------------------------------------ la vie de la guilde

    /** La guilde va disparaître : ses enclos ne sont plus à personne. */
    public synchronized void release(Guild guild) {
        List<OwnedPark> parks = owned.findByGuild(guild.id());
        owned.deleteByGuild(guild.id());
        parks.stream().flatMap(park -> catalog.findPark(park.mapId()).stream()).forEach(park -> {
            mounts.empty(park);
            refreshSign(park);
        });
    }

    /** Il n'est plus de cette guilde : ses dragodindes en quittent les enclos. */
    public void leaveGuild(CharacterId characterId) {
        mounts.leaveGuildParks(characterId);
    }

    @Override
    public synchronized void travel(CharacterId characterId, int mapId) {
        Optional<OnlinePlayer> player = freePlayer(characterId);
        if (player.isEmpty()) {
            return;
        }
        Optional<Membership> membership = guilds.membershipOf(characterId);
        Optional<MountPark> park = catalog.findPark(mapId).filter(found -> membership.isPresent()
                && owned.find(mapId).filter(owner -> owner.guildId().equals(membership.get().guild().id())).isPresent());
        if (park.isEmpty()) {
            tell(player.get(), new MountNotice.Told(MountMessage.GUILD_REQUIRED));
        } else if (!membership.orElseThrow().member().can(GuildRight.USE_MOUNT_PARKS)) {
            tell(player.get(), new MountNotice.Told(MountMessage.MISSING_RIGHT));
        } else if (!travel.travel(characterId, GuildTravel.PARK_POTION, new MapPosition(mapId, park.get().cellId()))) {
            tell(player.get(), new MountNotice.Told(MountMessage.OUT_OF_PARK_POTION));
        }
    }

    @Override
    public synchronized void leaveGame(CharacterId characterId) {
        openSales.remove(characterId);
    }

    // ------------------------------------------------------------------

    private Optional<OnlinePlayer> freePlayer(CharacterId characterId) {
        return presence.find(characterId).filter(player -> !player.fighting());
    }

    private Optional<OnlinePlayer> findOnline(AccountId accountId) {
        return presence.all().stream().filter(player -> player.character().accountId().equals(accountId)).findFirst();
    }

    private static void tell(OnlinePlayer player, MountNotice notice) {
        player.connection().notify(new CharacterNotification.MountChanged(notice));
    }
}
