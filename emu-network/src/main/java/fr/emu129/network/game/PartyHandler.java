package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.PartyResponse;

/** Le groupe du personnage. */
final class PartyHandler implements RequestHandler {

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;

    PartyHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.PartyInvite invite -> invite(invite.name());
            case GameRequest.PartyAccept accept -> useCases.party().accept(player.id());
            case GameRequest.PartyRefuse refuse -> useCases.party().refuse(player.id());
            case GameRequest.PartyLeave leaving -> {
                if (leaving.memberId().isEmpty() || leaving.memberId().getAsLong() == player.id().value()) {
                    useCases.party().leave(player.id());
                } else if (!useCases.party().kick(player.id(), new CharacterId(leaving.memberId().getAsLong()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.PartyPromotion promotion -> {
                if (!useCases.party().promote(player.id(), new CharacterId(promotion.memberId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.PartyFollow follow -> follow(follow);
            case GameRequest.PartyLocation location -> useCases.party().locate(player.id());
            default -> {
                return false;
            }
        }
        return true;
    }

    private void invite(String name) {
        PartyResponse.PartyInvitationFailed.Reason reason = switch (useCases.party().invite(player.id(), name)) {
            case SENT -> null;
            case NOT_FOUND -> PartyResponse.PartyInvitationFailed.Reason.NOT_FOUND;
            case ALREADY_IN_PARTY -> PartyResponse.PartyInvitationFailed.Reason.ALREADY_IN_PARTY;
            case FULL -> PartyResponse.PartyInvitationFailed.Reason.FULL;
        };
        if (reason != null) {
            sink.send(new PartyResponse.PartyInvitationFailed(reason, name));
        }
    }

    private void follow(GameRequest.PartyFollow follow) {
        CharacterId followed = new CharacterId(follow.memberId());
        if (follow.everyone()) {
            useCases.party().followAll(player.id(), followed, follow.follow());
        } else {
            useCases.party().follow(player.id(), followed, follow.follow());
        }
        sink.send(new MapResponse.Acknowledged());
    }
}
