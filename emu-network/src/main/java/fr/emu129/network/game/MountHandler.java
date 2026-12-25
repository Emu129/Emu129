package fr.emu129.network.game;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.MountId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.MountResponse;

/** Les messages des dragodindes et de l'enclos public, pour le personnage en jeu. */
final class MountHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MountHandler.class);

    private final MessageSink sink;
    private final MountUseCase mounts;
    private final CharacterId characterId;

    MountHandler(MessageSink sink, MountUseCase mounts, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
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
        sink.send(new InGameResponse.MountExperienceShare(status.share().percent()));
    }

    /** Une fois la carte décrite : son enclos public, s'il y en a un (Rp). */
    void showPark() {
        mounts.parkHere(characterId).ifPresent(park -> sink.send(new MountResponse.ParkShown(park.size())));
    }

    /** Le personnage est sur la carte d'un enclos public. */
    boolean inPark() {
        return mounts.parkHere(characterId).isPresent();
    }

    /** Compétence « Accéder » de la barrière d'un enclos. */
    void openPark() {
        switch (mounts.openPark(characterId)) {
            case MountUseCase.ParkOpening.Opened opened -> sink.send(new MountResponse.ParkOpened(
                    opened.stable().stream().map(MountMapper::toView).toList()));
            case MountUseCase.ParkOpening.Refused refused -> {
                LOGGER.debug("Mount park refused to {}: {}", characterId.value(), refused.reason());
                sink.send(new InGameResponse.ExchangeClosed(false));
            }
        }
    }

    void leavePark() {
        mounts.leavePark(characterId);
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
            case GameRequest.MountRequest.ParkMove move -> {
                MountUseCase.ParkMove kind = switch (move.action()) {
                    case 'C' -> MountUseCase.ParkMove.CERTIFICATE_TO_STABLE;
                    case 'c' -> MountUseCase.ParkMove.STABLE_TO_CERTIFICATE;
                    case 'g' -> MountUseCase.ParkMove.STABLE_TO_EQUIPPED;
                    default -> MountUseCase.ParkMove.EQUIPPED_TO_STABLE;
                };
                if (!mounts.moveInPark(characterId, kind, move.id())) {
                    LOGGER.debug("Mount park move {} {} of {} refused", move.action(), move.id(), characterId.value());
                }
            }
        }
    }
}
