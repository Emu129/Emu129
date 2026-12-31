package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;

public final class InMemoryOgrineLedger implements OgrineLedger {

    private final Map<AccountId, List<OgrineMovement>> movements = new HashMap<>();

    @Override
    public long balance(AccountId accountId) {
        return all(accountId).stream().mapToLong(OgrineMovement::amount).sum();
    }

    @Override
    public boolean record(AccountId accountId, OgrineMovement movement) {
        if (balance(accountId) + movement.amount() < 0) {
            return false;
        }
        movements.computeIfAbsent(accountId, id -> new ArrayList<>()).addFirst(movement);
        return true;
    }

    @Override
    public List<OgrineMovement> latest(AccountId accountId, int limit) {
        return all(accountId).stream().limit(limit).toList();
    }

    private List<OgrineMovement> all(AccountId accountId) {
        return movements.getOrDefault(accountId, List.of());
    }
}
