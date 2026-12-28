package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.domain.account.AccountId;

/** Un serveur de jeu réduit aux personnages de chaque compte. */
public final class FakeGameServer implements GameServerLink {

    private final Map<AccountId, List<CharacterSummary>> characters = new HashMap<>();

    public void addCharacter(AccountId owner, CharacterSummary character) {
        characters.computeIfAbsent(owner, account -> new ArrayList<>()).add(character);
    }

    @Override
    public boolean online() {
        return true;
    }

    @Override
    public Optional<GameAdmission> admit(AccountId accountId) {
        return Optional.empty();
    }

    @Override
    public List<CharacterSummary> characters(AccountId accountId) {
        return characters.getOrDefault(accountId, List.of());
    }

    @Override
    public boolean disconnect(AccountId accountId) {
        return false;
    }
}
