package fr.emu129.network.game;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.out.MountNotice;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ItemView;
import fr.emu129.protocol.outgoing.MountResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Traduit les dragodindes du domaine en messages du protocole. */
final class MountMapper {

    /** Numéro de l'enclos dans les messages de l'étable : aucune dragodinde n'y va avant l'élevage (EMU129-24). */
    static final int PARK = 2;

    /** Les dragodindes sont adultes dès leur arrivée : leur maturité est pleine. */
    private static final int MAX_MATURITY = 1000;

    private MountMapper() {
    }

    static MountResponse.MountView toView(MountSheet sheet) {
        Mount mount = sheet.mount();
        return new MountResponse.MountView(mount.id().value(), mount.model().id(), mount.name(), mount.gender().id(),
                mount.experience(), sheet.experienceFloor(), sheet.experienceCeiling(), mount.level(), true,
                mount.maxPods(), sheet.usedPods(), MAX_MATURITY, MAX_MATURITY, mount.maxEnergy(), mount.maxEnergy(),
                mount.model().bonusEffectsAt(mount.level()).stream()
                        .map(effect -> new ItemView.Effect(effect.effectId(), effect.min(), effect.max()))
                        .toList(),
                mount.chameleon() ? List.of(Mount.CHAMELEON_ABILITY) : List.of());
    }

    static MountResponse.StorageCounts toCounts(MountStorageCounts counts) {
        return new MountResponse.StorageCounts(counts.stabled(), MountPark.STABLE_CAPACITY, counts.parkSize(),
                counts.inBag(), counts.inBank(), counts.onSale());
    }

    private static MountResponse.Place toPlace(MountPlace place) {
        return switch (place) {
            case CERTIFICATE -> MountResponse.Place.CERTIFICATES;
            case STABLE -> MountResponse.Place.STABLE;
            case EQUIPPED -> MountResponse.Place.EQUIPPED;
        };
    }

    /** Vide pour l'enclos ({@link #PARK}) et pour un numéro inconnu. */
    static Optional<MountPlace> toPlace(int place) {
        return switch (place) {
            case 0 -> Optional.of(MountPlace.CERTIFICATE);
            case 1 -> Optional.of(MountPlace.STABLE);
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
                    new InGameResponse.MountExperienceShare(changed.percent());
            case MountNotice.Arrived arrived -> new MountResponse.Arrived(toPlace(arrived.place()),
                    toView(arrived.mount()));
            case MountNotice.Left left -> new MountResponse.Left(toPlace(left.place()), left.mountId().value());
            case MountNotice.StorageCounted counted -> toCounts(counted.counts());
            case MountNotice.LoadChanged changed ->
                    new MountResponse.LoadChanged(changed.usedPods(), changed.maxPods());
            case MountNotice.BagFull full -> new ChatResponse.ServerNotice(
                    "Ta monture est trop chargée pour porter cet objet.", InGameHandler.COMMAND_COLOR);
            case MountNotice.BagNotEmpty loaded -> new MountResponse.BagNotEmpty();
            case MountNotice.RiderChanged changed -> new MountResponse.RiderChanged(
                    InGameMapper.toActor(changed.actor()));
        };
    }
}
