package fr.emu129.application.service.world;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.world.ReadDocumentUseCase;
import fr.emu129.application.port.out.DocumentRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.ReadableDocument;

public final class ReadDocumentService implements ReadDocumentUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final DocumentRepository documents;
    private final Quests quests;

    public ReadDocumentService(PresenceRegistry presence, MapRepository maps, DocumentRepository documents,
                               Quests quests) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.documents = Objects.requireNonNull(documents, "documents");
        this.quests = Objects.requireNonNull(quests, "quests");
    }

    @Override
    public boolean read(CharacterId characterId, int cellId) {
        Optional<OnlinePlayer> reader = reader(characterId);
        Optional<ReadableDocument> document = reader
                .map(player -> documents.findOnMap(player.mapId()).get(cellId))
                .filter(found -> isClose(reader.orElseThrow(), cellId));
        document.ifPresent(found -> reader.orElseThrow().connection().notify(new GameNotification.DocumentOpened(found)));
        return document.isPresent();
    }

    @Override
    public boolean acceptQuest(CharacterId characterId, int questId) {
        return reader(characterId).filter(player -> documents.findOnMap(player.mapId()).entrySet().stream()
                        .filter(entry -> offers(entry, questId)).anyMatch(entry -> isClose(player, entry.getKey())))
                .isPresent() && quests.start(characterId, questId);
    }

    private static boolean offers(Map.Entry<Integer, ReadableDocument> entry, int questId) {
        return entry.getValue().questId().stream().anyMatch(offered -> offered == questId);
    }

    private Optional<OnlinePlayer> reader(CharacterId characterId) {
        return presence.find(characterId).filter(player -> !player.fighting());
    }

    private boolean isClose(OnlinePlayer player, int cellId) {
        return maps.findById(player.mapId()).map(MapLayout::of)
                .filter(layout -> layout.areClose(player.cellId(), cellId)).isPresent();
    }
}
