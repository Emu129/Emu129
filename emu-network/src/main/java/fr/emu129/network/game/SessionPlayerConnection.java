package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;

/** Envoie au client d'un joueur ce qui se passe autour de lui. */
final class SessionPlayerConnection implements PlayerConnection {

    private final MessageSink sink;

    SessionPlayerConnection(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @Override
    public void notify(GameNotification notification) {
        switch (notification) {
            case GameNotification.PlayerAppeared appeared ->
                    sink.send(new InGameResponse.ActorsAdded(List.of(InGameMapper.toActor(appeared.actor()))));
            case GameNotification.PlayerMoving moving -> sink.send(new InGameResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, moving.characterId().value(), moving.path().start(),
                    InGameMapper.toSegments(moving.path())));
            case GameNotification.PlayerDisappeared disappeared ->
                    sink.send(new InGameResponse.ActorRemoved(disappeared.characterId().value()));
            case GameNotification.ChatMessageReceived message -> sink.send(new ChatResponse.ChatMessage(
                    InGameMapper.outgoingSymbol(message.channel()), message.speaker().id().value(),
                    message.speaker().name().value(), message.text().value(), message.attachments()));
        }
    }
}
