package fr.emu129.application.service.inventory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.item.ManageEquipmentSetsUseCase;
import fr.emu129.application.port.out.EquipmentSetRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Wearer;

public final class EquipmentSetsService implements ManageEquipmentSetsUseCase {

    private final EquipmentSetRepository sets;
    private final Inventories inventories;
    private final PresenceRegistry presence;
    private final Wearers wearers;

    public EquipmentSetsService(EquipmentSetRepository sets, Inventories inventories, PresenceRegistry presence,
                                Wearers wearers) {
        this.sets = Objects.requireNonNull(sets, "sets");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.wearers = Objects.requireNonNull(wearers, "wearers");
    }

    @Override
    public List<EquipmentSet> sets(CharacterId characterId) {
        return sets.load(characterId);
    }

    @Override
    public boolean edit(CharacterId characterId, int number, int icon, String name) {
        if (!EquipmentSet.isNumber(number) || !EquipmentSet.isIcon(icon) || !EquipmentSet.isName(name)) {
            return false;
        }
        sets.save(characterId, find(characterId, number)
                .map(set -> set.renamed(icon, name))
                .orElseGet(() -> EquipmentSet.of(number, icon, name, inventories.of(characterId))));
        return true;
    }

    @Override
    public boolean saveWorn(CharacterId characterId, int number) {
        Optional<EquipmentSet> set = find(characterId, number);
        set.ifPresent(known -> sets.save(characterId, known.withEquipmentOf(inventories.of(characterId))));
        return set.isPresent();
    }

    @Override
    public void delete(CharacterId characterId, int number) {
        sets.delete(characterId, number);
    }

    @Override
    public Result equip(CharacterId characterId, int number) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new Result.Refused(Result.Reason.NOT_IN_GAME);
        }
        if (player.get().fighting()) {
            return new Result.Refused(Result.Reason.FIGHTING);
        }
        Optional<EquipmentSet> set = find(characterId, number);
        if (set.isEmpty()) {
            return new Result.Refused(Result.Reason.UNKNOWN_SET);
        }
        Wearer wearer = wearers.of(player.get());
        Inventory before = inventories.of(characterId);
        Inventory after = inventories.apply(characterId, before, set.get().fit(before, wearer));
        after = inventories.apply(characterId, after, after.unequipUnmet(wearer));
        return new Result.Equipped(set.get().missingFrom(after).stream().map(EquipmentSet.Piece::templateId)
                .toList());
    }

    private Optional<EquipmentSet> find(CharacterId characterId, int number) {
        return sets.load(characterId).stream().filter(set -> set.number() == number).findFirst();
    }
}
