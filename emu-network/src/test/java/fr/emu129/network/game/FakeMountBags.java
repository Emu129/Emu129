package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import fr.emu129.application.port.in.exchange.MountBagUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.MountBag;

/** Inventaire de dragodinde dont le test choisit le contenu ; absent par défaut. */
final class FakeMountBags implements MountBagUseCase {

    final List<String> calls = new ArrayList<>();
    Optional<MountBag> bag = Optional.empty();

    @Override
    public Optional<MountBag> open(CharacterId characterId) {
        return bag;
    }

    @Override
    public boolean isOpen(CharacterId characterId) {
        return bag.isPresent();
    }

    @Override
    public void deposit(CharacterId characterId, long itemId, int quantity) {
        calls.add("deposit " + itemId + " x" + quantity);
    }

    @Override
    public void depositAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds) {
        calls.add("deposit all " + new TreeSet<>(itemIds));
    }

    @Override
    public void withdraw(CharacterId characterId, long itemId, int quantity) {
        calls.add("withdraw " + itemId + " x" + quantity);
    }
}
