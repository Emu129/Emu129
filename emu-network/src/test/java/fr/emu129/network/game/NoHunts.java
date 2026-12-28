package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.in.hunt.HuntUseCase;
import fr.emu129.domain.character.CharacterId;

/** Personne ne chasse personne ; retient ce que le client a demandé. */
class NoHunts implements HuntUseCase {

    final List<String> calls = new ArrayList<>();

    @Override
    public void enterGame(CharacterId characterId) {
        calls.add("enter");
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        calls.add("leave");
    }

    @Override
    public void search(CharacterId characterId) {
        calls.add("search");
    }

    @Override
    public void cancel(CharacterId characterId) {
        calls.add("cancel");
    }

    @Override
    public void accept(CharacterId characterId) {
        calls.add("accept");
    }
}
