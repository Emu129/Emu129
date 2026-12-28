package fr.emu129.application.service.quest;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.SoulVesselRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.SoulVessel;

/** Les fragments de Dofus et le Bouclier des âmes : ils se chargent en combat, puis se remettent à Jack Kitshan. */
public final class SoulVessels {

    private final SoulVesselRepository vessels;
    private final Inventories inventories;
    private final Quests quests;

    public SoulVessels(SoulVesselRepository vessels, Inventories inventories, Quests quests) {
        this.vessels = Objects.requireNonNull(vessels, "vessels");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.quests = Objects.requireNonNull(quests, "quests");
    }

    /** Ce vainqueur a libéré ces âmes : ce qu'il porte les absorbe. Chacun en profite en entier, sans partage. */
    public void absorb(CharacterId winner, List<SoulStone.Soul> souls) {
        List<Integer> worn = inventories.of(winner).items().stream()
                .filter(item -> item.isEquipped() && SoulVessel.isVessel(item)).map(item -> item.template().id()).toList();
        for (int templateId : worn) {
            Inventory inventory = inventories.of(winner);
            vessels.findSoulVessel(templateId).flatMap(vessel -> vessel.absorb(inventory, souls))
                    .ifPresent(charged -> inventories.apply(winner, inventory, List.of(charged)));
        }
    }

    /** Il remet le premier de ses fragments pleins (ou le bouclier), porté ou dans le sac : ses quêtes avancent. */
    public void handOver(CharacterId owner) {
        Optional<Item> full = inventories.of(owner).items().stream().filter(SoulVessel::isFull).findFirst();
        full.flatMap(item -> vessels.findSoulVessel(item.template().id())).ifPresent(vessel -> {
            inventories.takeItems(owner, Map.of(full.get().id(), 1));
            vessel.objectiveIds().forEach(objectiveId -> quests.completeObjective(owner, objectiveId));
        });
    }
}
