package fr.emu129.application.service.npc;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Followers;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;

/**
 * Ce que les PNJ demandent en échange de leurs services : clef d'un passage, proposé seulement au joueur qui peut le
 * payer, et kamas ou objets d'une réponse payante.
 */
public final class Passages {

    private final NpcRepository npcs;
    private final Inventories inventories;
    private final Clock clock;

    /** @param clock heure qui décide du jour où les trousseaux retrouvent leurs clefs */
    public Passages(NpcRepository npcs, Inventories inventories, Clock clock) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Les passages que cette question propose au joueur sur cette carte, dans l'ordre. */
    public List<DialogPassage> offeredTo(CharacterId characterId, int mapId, int questionId) {
        List<DialogPassage> passages = npcs.findPassages(mapId, questionId);
        if (passages.isEmpty()) {
            return passages;
        }
        Inventory inventory = inventories.of(characterId);
        return passages.stream().filter(passage -> isPayable(passage, inventory)).toList();
    }

    /**
     * Prend au joueur la clef et les objets du passage.
     *
     * @return faux, sans rien prendre, s'il n'a plus de quoi payer
     */
    public boolean pay(CharacterId characterId, DialogPassage passage) {
        Inventory inventory = inventories.of(characterId);
        if (!isPayable(passage, inventory)) {
            return false;
        }
        if (passage.toll() != DialogPassage.Toll.SHOWN) {
            passage.key().ifPresent(key -> takeKey(characterId, passage, inventory, key));
        }
        takeItems(characterId, passage.items());
        return true;
    }

    /** Vrai si le joueur a les kamas et les objets demandés, et n'a pas déjà ce que la réponse donnerait. */
    public boolean canPay(CharacterId characterId, AnswerAction.Pay cost) {
        Inventory inventory = inventories.of(characterId);
        return inventories.kamasOf(characterId).orElse(Kamas.ZERO).amount() >= cost.kamas()
                && hasItems(cost.items(), inventory)
                && (cost.unlessOwned().isEmpty() || inventory.carried(cost.unlessOwned().getAsInt()) == 0);
    }

    /** Vrai si cette réponse livre un prisonnier que le joueur n'a pas : elle ne lui est pas proposée. */
    public boolean lacksFollower(CharacterId characterId, AnswerAction.Pay cost) {
        return cost.items().stream()
                .filter(item -> Followers.isFollower(item.templateId()))
                .anyMatch(item -> inventories.of(characterId).carried(item.templateId()) < item.quantity());
    }

    /** Prend au joueur ce que la réponse coûte ; à appeler après {@link #canPay}. */
    public void pay(CharacterId characterId, AnswerAction.Pay cost) {
        if (cost.kamas() > 0) {
            inventories.kamasOf(characterId).ifPresent(kamas ->
                    inventories.setKamas(characterId, new Kamas(kamas.amount() - cost.kamas())));
        }
        takeItems(characterId, cost.items());
    }

    private void takeItems(CharacterId characterId, List<DialogPassage.RequiredItem> items) {
        items.stream().filter(DialogPassage.RequiredItem::consumed)
                .forEach(item -> inventories.take(characterId, item.templateId(), item.quantity()));
    }

    private static boolean hasItems(List<DialogPassage.RequiredItem> items, Inventory inventory) {
        return items.stream().allMatch(item -> inventory.carried(item.templateId()) >= item.quantity());
    }

    private void takeKey(CharacterId characterId, DialogPassage passage, Inventory inventory, int key) {
        Optional<InventoryChange> keyringUse = passage.toll() == DialogPassage.Toll.KEY ? Optional.empty()
                : Keyring.use(inventory, key, today());
        keyringUse.ifPresentOrElse(change -> inventories.apply(characterId, inventory, List.of(change)),
                () -> inventories.take(characterId, key, 1));
    }

    private boolean isPayable(DialogPassage passage, Inventory inventory) {
        return hasKey(passage, inventory) && hasItems(passage.items(), inventory);
    }

    private boolean hasKey(DialogPassage passage, Inventory inventory) {
        if (passage.toll() == DialogPassage.Toll.FREE) {
            return true;
        }
        int key = passage.key().orElseThrow();
        boolean carried = inventory.carried(key) > 0;
        return switch (passage.toll()) {
            case FREE -> true;
            case KEY -> carried;
            case KEYRING -> Keyring.holds(inventory, key, today());
            case KEYRING_OR_KEY, SHOWN -> carried || Keyring.holds(inventory, key, today());
        };
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.systemDefault()));
    }
}
