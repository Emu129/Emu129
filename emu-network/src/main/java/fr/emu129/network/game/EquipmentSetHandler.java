package fr.emu129.network.game;

import java.util.Objects;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.item.ManageEquipmentSetsUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ItemView;

/** « Équipement rapide » : les ensembles du personnage, dans l'inventaire du client. */
final class EquipmentSetHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(EquipmentSetHandler.class);

    private final MessageSink sink;
    private final ManageEquipmentSetsUseCase sets;
    private final CharacterId characterId;

    EquipmentSetHandler(MessageSink sink, ManageEquipmentSetsUseCase sets, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.sets = Objects.requireNonNull(sets, "sets");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void sendAll() {
        IntStream.range(0, EquipmentSet.MAX_SETS).forEach(this::send);
    }

    void edit(GameRequest.EquipmentSetEdition edition) {
        if (!sets.edit(characterId, edition.number(), edition.icon(), edition.name())) {
            LOGGER.debug("Equipment set {} refused: icon {}, name {}", edition.number(), edition.icon(),
                    edition.name());
        }
        send(edition.number());
    }

    void saveWorn(int number) {
        sets.saveWorn(characterId, number);
        send(number);
    }

    void delete(int number) {
        sets.delete(characterId, number);
        send(number);
    }

    void equip(int number) {
        switch (sets.equip(characterId, number)) {
            case ManageEquipmentSetsUseCase.Result.Equipped equipped ->
                    sink.send(new InGameResponse.EquipmentSetEquipped(number, equipped.missingTemplates()));
            case ManageEquipmentSetsUseCase.Result.Refused refused -> {
                LOGGER.debug("Equipment set {} not equipped: {}", number, refused.reason());
                send(number);
            }
        }
    }

    private void send(int number) {
        sink.send(sets.sets(characterId).stream().filter(set -> set.number() == number).findFirst()
                .<InGameResponse>map(EquipmentSetHandler::toContent)
                .orElseGet(() -> new InGameResponse.EquipmentSetEmpty(number)));
    }

    private static InGameResponse.EquipmentSetContent toContent(EquipmentSet set) {
        return new InGameResponse.EquipmentSetContent(set.number(), set.icon(), set.name(), set.pieces().stream()
                .map(piece -> new ItemView(piece.itemId().value(), piece.templateId(), 1, piece.slot().position(),
                        InGameMapper.toEffects(piece.effects())))
                .toList());
    }
}
