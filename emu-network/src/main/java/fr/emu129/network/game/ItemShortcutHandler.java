package fr.emu129.network.game;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.item.ManageItemShortcutsUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemShortcut;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.InGameResponse;

/** La barre d'objets du client. */
final class ItemShortcutHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ItemShortcutHandler.class);

    private final MessageSink sink;
    private final ManageItemShortcutsUseCase shortcuts;
    private final CharacterId characterId;

    ItemShortcutHandler(MessageSink sink, ManageItemShortcutsUseCase shortcuts, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.shortcuts = Objects.requireNonNull(shortcuts, "shortcuts");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void sendAll() {
        shortcuts.shortcuts(characterId).stream().map(ItemShortcutHandler::toContent).forEach(sink::send);
    }

    void add(GameRequest.ItemShortcutAddition addition) {
        if (shortcuts.add(characterId, addition.position(), addition.itemId())) {
            send(addition.position());
        } else {
            LOGGER.debug("Item shortcut refused: {}", addition);
        }
    }

    void move(GameRequest.ItemShortcutMove move) {
        if (shortcuts.move(characterId, move.from(), move.to())) {
            send(move.from());
            send(move.to());
        } else {
            LOGGER.debug("Item shortcut not moved: {}", move);
        }
    }

    void remove(int position) {
        if (shortcuts.remove(characterId, position)) {
            send(position);
        }
    }

    private void send(int position) {
        sink.send(shortcuts.shortcuts(characterId).stream().filter(shortcut -> shortcut.position() == position)
                .findFirst().map(ItemShortcutHandler::toContent)
                .orElseGet(() -> new InGameResponse.ItemShortcutRemoved(position)));
    }

    private static InGameResponse toContent(ItemShortcut shortcut) {
        return new InGameResponse.ItemShortcutContent(shortcut.position(), shortcut.templateId(),
                InGameMapper.toEffects(shortcut.effects()));
    }
}
