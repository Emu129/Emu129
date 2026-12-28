package fr.emu129.network.game;

import fr.emu129.application.port.in.hunt.HuntUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntSearchStatus;
import fr.emu129.protocol.incoming.GameRequest.HuntRequest;
import fr.emu129.protocol.outgoing.HuntResponse;

/** Les messages des traques. */
final class HuntHandler {

    /** Im1198 : la cible reste introuvable. */
    static final String TARGET_NOT_FOUND_MESSAGE = "1198";

    private HuntHandler() {
    }

    static void handle(HuntRequest request, HuntUseCase hunts, CharacterId characterId) {
        switch (request) {
            case SEARCH -> hunts.search(characterId);
            case CANCEL -> hunts.cancel(characterId);
            case ACCEPT -> hunts.accept(characterId);
            default -> throw new IllegalStateException("Unexpected request " + request);
        }
    }

    static HuntResponse toTarget(AllegianceNotification.HuntTargetChanged changed) {
        return new HuntResponse.Target(changed.targetId().map(CharacterId::value));
    }

    static HuntResponse toStatus(AllegianceNotification.HuntSearchChanged changed) {
        return new HuntResponse.SearchChanged(toStatus(changed.before()), toStatus(changed.after()),
                changed.lastOutcome().map(HuntHandler::toResult).orElse(HuntResponse.LastResult.NONE));
    }

    private static HuntResponse.LastResult toResult(Hunt.Outcome outcome) {
        return switch (outcome) {
            case WON -> HuntResponse.LastResult.WON;
            case LOST -> HuntResponse.LastResult.LOST;
            case RUNNING, ABANDONED -> HuntResponse.LastResult.NONE;
        };
    }

    private static HuntResponse.Status toStatus(HuntSearchStatus status) {
        return switch (status) {
            case NOT_SEARCHING -> HuntResponse.Status.NOT_IN_MATCHMAKING;
            case WAITING_FOR_TARGET -> HuntResponse.Status.WAITING_FOR_TARGET;
            case TARGET_FOUND -> HuntResponse.Status.WAITING_FOR_START_CONFIRMATION;
            case TIMED_OUT -> HuntResponse.Status.WAITING_FOR_START_CONFIRMATION_TIMEOUT;
            case LEFT -> HuntResponse.Status.PLAYER_LEFT_MATCHMAKING;
            case STARTED -> HuntResponse.Status.HUNT_STARTED;
        };
    }
}
