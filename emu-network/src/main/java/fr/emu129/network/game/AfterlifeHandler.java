package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.world.GameMap;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** La mort du personnage en jeu : ce qui lui est refusé, et le chemin du retour. */
final class AfterlifeHandler {

    /** « Tu viens de succomber à tes blessures… » : le client propose de libérer son âme. */
    static final int DEAD_MESSAGE = 12;
    private static final char EXCHANGE_IMPOSSIBLE = 'E';

    private final MessageSink sink;
    private final AfterlifeUseCase afterlife;
    private final CharacterId characterId;

    AfterlifeHandler(MessageSink sink, AfterlifeUseCase afterlife, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.afterlife = Objects.requireNonNull(afterlife, "afterlife");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /** En arrivant sur une carte : un mort garde ses interdictions, et une tombe peut libérer son âme. */
    void describe() {
        LifeState state = afterlife.stateOf(characterId);
        if (state != LifeState.ALIVE) {
            sink.send(AfterlifeMapper.toRestrictions(state));
        }
        if (state == LifeState.TOMB) {
            sink.send(new ChatResponse.ServerDialog(DEAD_MESSAGE, ""));
        }
    }

    /** @return la carte où l'âme arrive */
    Optional<GameMap> release() {
        return afterlife.releaseSoul(characterId);
    }

    void arrived() {
        afterlife.approachPhoenix(characterId);
    }

    /** Refuse, avec la réponse que le client attend, ce qu'un mort ne peut pas faire. */
    boolean refuses(GameRequest request) {
        Optional<ServerMessage> refusal = refusalOf(request);
        if (refusal.isEmpty()) {
            return false;
        }
        LifeState state = afterlife.stateOf(characterId);
        if (state == LifeState.ALIVE || state == LifeState.GHOST && request instanceof GameRequest.MovementRequest) {
            return false;
        }
        sink.send(refusal.get());
        return true;
    }

    private static Optional<ServerMessage> refusalOf(GameRequest request) {
        return switch (request) {
            case GameRequest.MovementRequest movement -> Optional.of(new InGameResponse.ActionRefused());
            case GameRequest.Interaction interaction -> Optional.of(new InGameResponse.ActionRefused());
            case GameRequest.DialogStart dialog -> Optional.of(new InGameResponse.DialogRefused());
            case GameRequest.ZaapTravel travel -> Optional.of(new InGameResponse.ZaapRefused());
            case GameRequest.ZaapiTravel travel -> Optional.of(new InGameResponse.ZaapiRefused());
            case GameRequest.ExchangeRequest exchange ->
                    Optional.of(new InGameResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
            case GameRequest.EmoteUse emote -> Optional.of(new InGameResponse.EmoteRefused());
            case GameRequest.ItemUse use ->
                    Optional.of(new InGameResponse.ItemRefused(InGameResponse.ItemRefused.Reason.OTHER));
            case GameRequest.MerchantQuote quote -> Optional.of(new InGameResponse.ActionRefused());
            case GameRequest.MerchantStart start -> Optional.of(new InGameResponse.ActionRefused());
            case GameRequest.MountRequest mount -> Optional.of(new InGameResponse.ActionRefused());
            default -> Optional.empty();
        };
    }
}
