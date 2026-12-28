package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.Map;

import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.domain.account.AccountId;

public final class InMemoryCharacterCountStore implements CharacterCountStore {

    private final Map<Integer, Map<AccountId, Integer>> servers = new HashMap<>();

    @Override
    public Map<Integer, Integer> findByAccount(AccountId accountId) {
        Map<Integer, Integer> counts = new HashMap<>();
        servers.forEach((server, accounts) -> {
            if (accounts.containsKey(accountId)) {
                counts.put(server, accounts.get(accountId));
            }
        });
        return counts;
    }

    @Override
    public void update(int serverId, AccountId accountId, int characters) {
        Map<AccountId, Integer> accounts = servers.computeIfAbsent(serverId, id -> new HashMap<>());
        if (characters == 0) {
            accounts.remove(accountId);
        } else {
            accounts.put(accountId, characters);
        }
    }

    @Override
    public void replaceAll(int serverId, Map<AccountId, Integer> characters) {
        servers.put(serverId, new HashMap<>(characters));
    }
}
