package fr.emu129.network.game;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ItemView;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.MountResponse;
import fr.emu129.protocol.outgoing.ParkMountView;
import fr.emu129.protocol.outgoing.ServerMessage;
import fr.emu129.protocol.outgoing.SocialResponse;

/** Traduit les dragodindes du domaine en messages du protocole. */
final class MountMapper {

    /** Les dragodindes en liberté ont sur la carte des identifiants d'acteur négatifs, à partir de celui-ci. */
    private static final long FIRST_ACTOR_ID = -1_000_000;
    /** SRV_MSG_17 : « L'un de vos enclos vient d'être acheté %1 kamas par la guilde %2… » */
    private static final int PARK_SOLD_DIALOG_ID = 17;

    private MountMapper() {
    }

    static MountResponse.MountView toView(MountSheet sheet) {
        Mount mount = sheet.mount();
        MountGauges gauges = mount.gauges();
        return new MountResponse.MountView(mount.id().value(), mount.model().id(), mount.name(), mount.gender().id(),
                mount.experience(), sheet.experienceFloor(), sheet.experienceCeiling(), mount.level(),
                mount.mountable(), mount.maxPods(), new MountResponse.Gauges(gauges.stamina(), gauges.maturity(),
                mount.model().maxMaturity(), gauges.energy(), mount.maxEnergy(), gauges.serenity(), gauges.love(),
                gauges.tiredness()),
                new MountResponse.Breeding(mount.model().wild(), mount.breeding().ancestry().races(),
                        sheet.pregnantHours(), mount.fertile(), mount.breeding().castrated(),
                        mount.breeding().reproductions()),
                mount.model().bonusEffectsAt(mount.level()).stream()
                        .map(effect -> new ItemView.Effect(effect.effectId(), effect.min(), effect.max()))
                        .toList(),
                mount.abilities().stream().map(MountAbility::id).sorted().toList());
    }

    static MountResponse.StorageCounts toCounts(MountStorageCounts counts) {
        return new MountResponse.StorageCounts(counts.stabled(), MountPark.STABLE_CAPACITY, counts.parked(),
                counts.parkSize(),
                counts.inBag(), counts.inBank(), counts.onSale());
    }

    private static MountResponse.Place toPlace(MountPlace place) {
        return switch (place) {
            case CERTIFICATE -> MountResponse.Place.CERTIFICATES;
            case STABLE -> MountResponse.Place.STABLE;
            case PARK -> MountResponse.Place.PARK;
            case EQUIPPED -> MountResponse.Place.EQUIPPED;
        };
    }

    static long toActorId(MountId mountId) {
        return FIRST_ACTOR_ID - mountId.value();
    }

    /** Vide si cet acteur n'est pas une dragodinde en liberté. */
    static Optional<MountId> toMountId(long actorId) {
        return actorId < FIRST_ACTOR_ID ? Optional.of(new MountId(FIRST_ACTOR_ID - actorId)) : Optional.empty();
    }

    static ParkMountView toActor(ParkedMount parked) {
        Mount mount = parked.mount();
        return new ParkMountView(parked.cellId(), parked.orientation().id(), toActorId(mount.id()), mount.name(),
                mount.size(), parked.ownerName(), mount.level(), mount.model().id());
    }

    /** Un enclos public n'a ni propriétaire, ni prix, ni nombre d'objets : chacun y pose les siens. */
    static MountResponse.ParkShown toPark(ParkSign sign) {
        MountPark park = sign.park();
        return park.isPublic()
                ? new MountResponse.ParkShown(MountResponse.ParkShown.PUBLIC, 0, park.size(), 0, Optional.empty())
                : new MountResponse.ParkShown(
                        sign.guild().map(guild -> guild.id().value()).orElse(MountResponse.ParkShown.NOBODY),
                        sign.salePrice(), park.size(), park.maxLaidObjects(), sign.guild().map(GuildMapper::toBadge));
    }

    static MountResponse.LaidObjects toLaidObjects(List<LaidObject> objects) {
        return new MountResponse.LaidObjects(objects.stream()
                .map(object -> new MountResponse.LaidObjects.LaidObject(object.cellId(), object.item().templateId(),
                        object.durability(), object.item().durability()))
                .toList());
    }

    /** Numéro du message dans le fichier lang : 0 et 1 en tête pour une information ou une erreur. */
    private static String messageId(MountMessage message) {
        return switch (message) {
            case STABLE_FULL -> "1105";
            case PARK_FULL -> "1107";
            case TOO_YOUNG_TO_RIDE -> "1176";
            case EXHAUSTED -> "1113";
            case REFUSES_TO_CARRY -> "1114";
            case ENJOYED_MEAL -> "0105";
            case REFUSES_FOOD -> "190";
            case PUBLIC_PARK_UNCHANGEABLE -> "192";
            case ONE_BIRTH -> "1110";
            case SEVERAL_BIRTHS -> "1111";
            case LITTER_LOST -> "1112";
            case WILD_MALE_FLED -> "0111";
            case WILD_FEMALE_FLED -> "0112";
            case WRONG_GUILD -> "1100";
            case MISSING_RIGHT -> "1101";
            case PARK_NOT_YOURS -> "193";
            case PUBLIC_PARK_NOT_SOLD -> "194";
            case PARK_NOT_YOURS_TO_SELL -> "195";
            case PUBLIC_PARK_NOT_BOUGHT -> "196";
            case PARK_NOT_FOR_SALE -> "197";
            case LEADER_BUYS -> "198";
            case PARK_LIMIT -> "1103";
            case NOT_ENOUGH_KAMAS -> "182";
            case GUILD_REQUIRED -> "1135";
            case OUT_OF_PARK_POTION -> "1159";
            case STABLED_BY_SALE -> "0158";
            case STABLED_BY_GUILDMATE -> "0181";
        };
    }

    /** Vide pour un numéro inconnu. */
    static Optional<MountPlace> toPlace(int place) {
        return switch (place) {
            case 0 -> Optional.of(MountPlace.CERTIFICATE);
            case 1 -> Optional.of(MountPlace.STABLE);
            case 2 -> Optional.of(MountPlace.PARK);
            case 3 -> Optional.of(MountPlace.EQUIPPED);
            default -> Optional.empty();
        };
    }

    static ServerMessage toMessage(MountNotice notice) {
        return switch (notice) {
            case MountNotice.Equipped equipped -> new MountResponse.Equipped(toView(equipped.mount()));
            case MountNotice.Unequipped unequipped -> new MountResponse.Unequipped();
            case MountNotice.RidingChanged changed -> new MountResponse.RidingChanged(changed.riding());
            case MountNotice.Renamed renamed -> new MountResponse.Renamed(renamed.name());
            case MountNotice.ExperienceShareChanged changed ->
                    new CharacterResponse.MountExperienceShare(changed.percent());
            case MountNotice.Arrived arrived -> new MountResponse.Arrived(toPlace(arrived.place()),
                    toView(arrived.mount()));
            case MountNotice.Left left -> new MountResponse.Left(toPlace(left.place()), left.mountId().value());
            case MountNotice.StorageCounted counted -> toCounts(counted.counts());
            case MountNotice.LoadChanged changed ->
                    new MountResponse.LoadChanged(changed.usedPods(), changed.maxPods());
            case MountNotice.BagFull full -> new ChatResponse.ServerNotice(
                    "Ta monture est trop chargée pour porter cet objet.", InGameHandler.COMMAND_COLOR);
            case MountNotice.BagNotEmpty loaded -> new MountResponse.BagNotEmpty();
            case MountNotice.Told told -> new ChatResponse.InfoMessage(messageId(told.message()),
                    String.join("~", told.parameters()));
            case MountNotice.ParkedMountShown shown ->
                    new MapResponse.ActorsAdded(List.of(toActor(shown.mount())));
            case MountNotice.ParkedMountGone gone -> new MapResponse.ActorRemoved(toActorId(gone.mountId()));
            case MountNotice.ParkedMountMoving moving -> new MapResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, toActorId(moving.mountId()), moving.path().start(),
                    InGameMapper.toSegments(moving.path()));
            case MountNotice.ParkedMountEmoting emoting -> new SocialResponse.EmotePlayed(
                    toActorId(emoting.mountId()), OptionalInt.of(emoting.emoteId()));
            case MountNotice.ParkedMountTurned turned -> new MapResponse.DirectionChanged(
                    toActorId(turned.mountId()), turned.orientation().id());
            case MountNotice.LaidObjectsShown shown -> toLaidObjects(shown.objects());
            case MountNotice.LaidObjectUsed used -> new MountResponse.LaidObjectUsed(used.cellId());
            case MountNotice.LaidObjectRemoved removed -> new MountResponse.LaidObjectRemoved(removed.cellId());
            case MountNotice.ParkSignShown shown -> toPark(shown.sign());
            case MountNotice.ParkSaleOpened opened ->
                    new MountResponse.ParkSaleOpened(opened.mapId(), opened.price());
            case MountNotice.ParkSaleClosed closed -> new MountResponse.ParkSaleClosed();
            case MountNotice.ParkSold sold -> new ChatResponse.ServerDialog(PARK_SOLD_DIALOG_ID,
                    sold.sale().price() + ";" + sold.sale().buyingGuildName());
            case MountNotice.RiderChanged changed -> new MountResponse.RiderChanged(
                    InGameMapper.toActor(changed.actor()));
        };
    }
}
