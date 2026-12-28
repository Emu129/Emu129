package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;

/** /away, /invisible, /whois et /whoami. */
final class AvailabilityHandler {

    private static final String NOW_AWAY = "037";
    private static final String BACK = "038";
    private static final String NOW_INVISIBLE = "050";
    private static final String VISIBLE_AGAIN = "051";
    private static final String AWAY_REMINDER = "072";
    private static final String RECIPIENT_UNREACHABLE = "114";
    private static final int UNKNOWN_AREA = -1;

    private final MessageSink sink;
    private final AvailabilityUseCase availability;
    private final CharacterId characterId;

    AvailabilityHandler(MessageSink sink, AvailabilityUseCase availability, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.availability = Objects.requireNonNull(availability, "availability");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void toggleAway() {
        inform(availability.toggleAway(characterId) ? NOW_AWAY : BACK, "");
    }

    void toggleInvisible() {
        inform(availability.toggleInvisible(characterId) ? NOW_INVISIBLE : VISIBLE_AGAIN, "");
    }

    void whoIs(String name) {
        sink.send(availability.whoIs(characterId, name)
                .<ChatResponse>map(found -> new ChatResponse.PlayerLocated(found.accountNickname(), found.fighting(),
                        found.characterName(), found.areaId().orElse(UNKNOWN_AREA)))
                .orElseGet(() -> new ChatResponse.PlayerNotLocated(name)));
    }

    /** Après un message privé remis : un absent ne verra peut-être pas la réponse. */
    void remindWhenAway() {
        if (availability.isAway(characterId)) {
            inform(AWAY_REMINDER, "");
        }
    }

    void explainUnreachable(String recipient) {
        inform(RECIPIENT_UNREACHABLE, recipient);
    }

    private void inform(String messageId, String parameters) {
        sink.send(new ChatResponse.InfoMessage(messageId, parameters));
    }
}
