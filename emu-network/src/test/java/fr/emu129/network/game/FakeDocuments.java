package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.in.world.ReadDocumentUseCase;
import fr.emu129.domain.character.CharacterId;

final class FakeDocuments implements ReadDocumentUseCase {

    final List<String> calls = new ArrayList<>();

    @Override
    public boolean read(CharacterId characterId, int cellId) {
        calls.add("read " + cellId);
        return true;
    }

    @Override
    public boolean acceptQuest(CharacterId characterId, int questId) {
        calls.add("quest " + questId);
        return true;
    }
}
