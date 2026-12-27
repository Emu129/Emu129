package fr.emu129.application.service.exchange;

import fr.emu129.application.port.out.BankRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/** Le coffre en banque d'un compte. */
record AccountVault(BankRepository banks, AccountId account) implements Vault {

    @Override
    public Bank load() {
        return banks.load(account);
    }

    @Override
    public Item add(ItemDraft draft) {
        return banks.add(account, draft);
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        banks.updateQuantity(id, quantity);
    }

    @Override
    public void delete(ItemId id) {
        banks.delete(id);
    }

    @Override
    public void updateKamas(Kamas kamas) {
        banks.updateKamas(account, kamas);
    }
}
