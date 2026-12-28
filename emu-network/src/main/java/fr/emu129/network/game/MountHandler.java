package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.exchange.MountBagUseCase;
import fr.emu129.application.port.in.mount.GuildParkUseCase;
import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.MountBag;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.MountResponse;
import fr.emu129.protocol.outgoing.ParkMountView;

/** Les messages des dragodindes et des enclos, pour le personnage en jeu. */
final class MountHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MountHandler.class);

    private final MessageSink sink;
    private final MountUseCase mounts;
    private final MountBagUseCase bags;
    private final GuildParkUseCase parks;
    private final CharacterId characterId;

    MountHandler(MessageSink sink, MountUseCase mounts, MountBagUseCase bags, GuildParkUseCase parks,
                 CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.bags = Objects.requireNonNull(bags, "bags");
        this.parks = Objects.requireNonNull(parks, "parks");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /** À l'accueil : la dragodinde équipée (Re+), s'il en a une, et la part d'expérience qu'il lui donne (Rx). */
    void welcome() {
        MountUseCase.Status status = mounts.status(characterId);
        status.equipped().ifPresent(sheet -> {
            sink.send(new MountResponse.Equipped(MountMapper.toView(sheet)));
            if (sheet.mount().ridden()) {
                sink.send(new MountResponse.RidingChanged(true));
            }
        });
        sink.send(new CharacterResponse.MountExperienceShare(status.share().percent()));
    }

    /** Les dragodindes en liberté dans l'enclos de la carte, à décrire avec ses autres occupants. */
    List<ParkMountView> mountsAround() {
        return mounts.lookAtPark(characterId).mounts().stream().map(MountMapper::toActor).toList();
    }

    /** Une fois la carte décrite : son enclos, s'il y en a un (Rp), et ses objets d'élevage (GDO). */
    void showPark() {
        parks.signHere(characterId).ifPresent(sign -> {
            sink.send(MountMapper.toPark(sign));
            List<LaidObject> objects = mounts.lookAtPark(characterId).objects();
            if (!objects.isEmpty()) {
                sink.send(MountMapper.toLaidObjects(objects));
            }
        });
    }

    /** Une attitude peut faire venir ou fuir une de ses dragodindes en liberté. */
    void emote(int emoteId) {
        mounts.callParkedMount(characterId, emoteId);
    }

    /** Faux si l'objet n'est pas un objet d'élevage : il s'utilise autrement. */
    boolean useItem(GameRequest.ItemUse use) {
        return mounts.useBreedingItem(characterId, use.itemId(), use.cellId());
    }

    /** Un objet déposé sur la dragodinde équipée la nourrit. */
    void feed(GameRequest.ItemMove move) {
        if (!mounts.feedEquipped(characterId, move.itemId(), move.quantity())) {
            sink.send(new MapResponse.Acknowledged());
        }
    }

    /** Le personnage est à l'intérieur d'un enclos. */
    boolean inPark() {
        return mounts.standsInPark(characterId);
    }

    /** Compétence « Accéder » de la barrière d'un enclos. */
    void openPark() {
        switch (mounts.openPark(characterId)) {
            case MountUseCase.ParkOpening.Opened opened -> {
                sink.send(new MountResponse.ParkOpened(toViews(opened.stable()), toViews(opened.parked()),
                        toViews(opened.certified())));
                sink.send(MountMapper.toCounts(opened.counts()));
            }
            case MountUseCase.ParkOpening.Refused refused -> {
                LOGGER.debug("Mount park refused to {}: {}", characterId.value(), refused.reason());
                sink.send(new ExchangeResponse.ExchangeClosed(false));
            }
        }
    }

    private static List<MountResponse.MountView> toViews(List<MountSheet> sheets) {
        return sheets.stream().map(MountMapper::toView).toList();
    }

    void leavePark() {
        mounts.leavePark(characterId);
    }

    /** ER15 : l'inventaire de sa dragodinde équipée ; faux s'il ne s'ouvre pas. */
    boolean openBag() {
        Optional<MountBag> opened = bags.open(characterId);
        opened.ifPresent(bag -> {
            sink.send(new MountResponse.BagOpened());
            sink.send(new ExchangeResponse.StorageContent(
                    bag.items().items().stream().map(InGameMapper::toItem).toList(), 0));
            sink.send(new MountResponse.LoadChanged(bag.usedPods(), bag.maxPods()));
        });
        return opened.isPresent();
    }

    /** Faux si l'inventaire de sa dragodinde n'est pas ouvert : l'objet va ailleurs. */
    boolean moveItem(GameRequest.ExchangeItemMove move) {
        if (!bags.isOpen(characterId)) {
            return false;
        }
        if (move.added()) {
            bags.deposit(characterId, move.itemId(), move.quantity());
        } else {
            bags.withdraw(characterId, move.itemId(), move.quantity());
        }
        return true;
    }

    /** Comme {@link #moveItem}, pour tous les objets montrés. */
    boolean loadAll(GameRequest.TransferAll transfer) {
        if (!bags.isOpen(characterId)) {
            return false;
        }
        bags.depositAll(characterId, transfer.onlyStored(), transfer.itemIds());
        return true;
    }

    void handle(GameRequest.MountRequest request) {
        switch (request) {
            case GameRequest.MountRequest.Description description -> {
                if (description.mountId() > 0) {
                    mounts.describe(new MountId(description.mountId())).ifPresent(sheet ->
                            sink.send(new MountResponse.Description(MountMapper.toView(sheet))));
                }
            }
            case GameRequest.MountRequest.Rename rename -> mounts.rename(characterId, rename.name());
            case GameRequest.MountRequest.Ride ride -> {
                if (mounts.toggleRide(characterId) == MountUseCase.RideResult.REFUSED) {
                    sink.send(new MountResponse.RideRefused());
                }
            }
            case GameRequest.MountRequest.ExperienceShare share ->
                    mounts.changeExperienceShare(characterId, share.percent());
            case GameRequest.MountRequest.Free free -> mounts.free(characterId);
            case GameRequest.MountRequest.Move move -> move(move);
            case GameRequest.MountRequest.RenameIn rename -> report(rename, inPlace(rename.place(), rename.mountId(),
                    place -> mounts.renameIn(characterId, place, new MountId(rename.mountId()), rename.name())));
            case GameRequest.MountRequest.FreeIn free -> report(free, inPlace(free.place(), free.mountId(),
                    place -> mounts.freeIn(characterId, place, new MountId(free.mountId()))));
            case GameRequest.MountRequest.ParkedDescription description ->
                    MountMapper.toMountId(description.actorId())
                            .flatMap(mountId -> mounts.describeParked(characterId, mountId))
                            .ifPresent(sheet -> sink.send(new MountResponse.Description(MountMapper.toView(sheet))));
            case GameRequest.MountRequest.FeedIn meal -> report(meal, inPlace(meal.place(), meal.mountId(),
                    place -> mounts.feedIn(characterId, place, new MountId(meal.mountId()), meal.foodId(),
                            meal.quantity())));
            case GameRequest.MountRequest.CastrateIn castration -> report(castration,
                    inPlace(castration.place(), castration.mountId(),
                            place -> mounts.castrateIn(characterId, place, new MountId(castration.mountId()))));
            case GameRequest.MountRequest.ParkPurchase purchase -> parks.buy(characterId, purchase.price());
            case GameRequest.MountRequest.ParkPriceChange change -> parks.setPrice(characterId, change.price());
            case GameRequest.MountRequest.ParkSaleClose close -> parks.closeSaleWindow(characterId);
            case GameRequest.MountRequest.LaidObjectRemoval removal ->
                    mounts.removeLaidObject(characterId, removal.cellId());
            case GameRequest.MountRequest.Castrate castration -> report(castration, mounts.castrate(characterId));
        }
    }

    private void move(GameRequest.MountRequest.Move move) {
        MountUseCase.MoveResult result = MountMapper.toPlace(move.to())
                .filter(to -> move.mountId() > 0)
                .flatMap(to -> MountMapper.toPlace(move.from()).map(from ->
                        mounts.move(characterId, from, to, new MountId(move.mountId()))))
                .orElse(MountUseCase.MoveResult.REFUSED);
        if (result == MountUseCase.MoveResult.ALREADY_EQUIPPED) {
            sink.send(new MountResponse.AlreadyEquipped());
        }
        report(move, result != MountUseCase.MoveResult.REFUSED);
    }

    private static boolean inPlace(int place, long mountId, Predicate<MountPlace> action) {
        return mountId > 0 && MountMapper.toPlace(place).filter(action).isPresent();
    }

    private void report(GameRequest.MountRequest request, boolean accepted) {
        if (!accepted) {
            LOGGER.debug("Mount request of {} refused: {}", characterId.value(), request);
            sink.send(new MapResponse.Acknowledged());
        }
    }
}
