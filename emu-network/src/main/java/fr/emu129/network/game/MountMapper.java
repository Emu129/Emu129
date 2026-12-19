package fr.emu129.network.game;

import java.util.List;

import fr.emu129.application.port.out.MountNotice;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ItemView;
import fr.emu129.protocol.outgoing.MountResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Traduit les dragodindes du domaine en messages du protocole. */
final class MountMapper {

    /** Les dragodindes sont adultes dès leur arrivée : leur maturité est pleine. */
    private static final int MAX_MATURITY = 1000;

    private MountMapper() {
    }

    static MountResponse.MountView toView(MountSheet sheet) {
        Mount mount = sheet.mount();
        return new MountResponse.MountView(mount.id().value(), mount.model().id(), mount.name(), mount.gender().id(),
                mount.experience(), sheet.experienceFloor(), sheet.experienceCeiling(), mount.level(), true,
                mount.maxPods(), MAX_MATURITY, MAX_MATURITY, mount.maxEnergy(), mount.maxEnergy(),
                mount.model().bonusEffectsAt(mount.level()).stream()
                        .map(effect -> new ItemView.Effect(effect.effectId(), effect.min(), effect.max()))
                        .toList(),
                mount.chameleon() ? List.of(Mount.CHAMELEON_ABILITY) : List.of());
    }

    static ServerMessage toMessage(MountNotice notice) {
        return switch (notice) {
            case MountNotice.Equipped equipped -> new MountResponse.Equipped(toView(equipped.mount()));
            case MountNotice.Unequipped unequipped -> new MountResponse.Unequipped();
            case MountNotice.RidingChanged changed -> new MountResponse.RidingChanged(changed.riding());
            case MountNotice.Renamed renamed -> new MountResponse.Renamed(renamed.name());
            case MountNotice.ExperienceShareChanged changed ->
                    new InGameResponse.MountExperienceShare(changed.percent());
            case MountNotice.StableAdded added -> new MountResponse.StableAdded(toView(added.mount()));
            case MountNotice.StableRemoved removed -> new MountResponse.StableRemoved(removed.mountId().value());
            case MountNotice.RiderChanged changed -> new MountResponse.RiderChanged(
                    InGameMapper.toActor(changed.actor()));
        };
    }
}
