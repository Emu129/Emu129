package fr.emu129.application.service.inventory;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.Pets;

/** Fait vivre les familiers des joueurs : repas, combats et retours en jeu. */
public final class PetCare {

    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final PresenceRegistry presence;
    private final Clock clock;

    public PetCare(Inventories inventories, ItemTemplateRepository templates, PresenceRegistry presence, Clock clock) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Donne à manger au familier porté ; faux s'il n'en veut pas. */
    boolean feed(CharacterId owner, Inventory inventory, Item food) {
        Optional<Pets.Outcome> outcome = Pets.feed(inventory, food.id(), clock.instant(), templates::findById);
        outcome.ifPresent(fed -> apply(owner, inventory, fed));
        return outcome.isPresent();
    }

    /** Ce familier rend ce qu'il a mangé ; faux s'il n'a rien à rendre. */
    boolean giveBack(CharacterId owner, Inventory inventory, Item pet) {
        List<InventoryChange> changes = Pets.giveBack(inventory, pet, templates::findById);
        if (!changes.isEmpty()) {
            inventories.apply(owner, inventory, changes);
        }
        return !changes.isEmpty();
    }

    /** Le joueur arrive en jeu : son familier l'accueille, ou lui reproche de l'avoir oublié. */
    void welcome(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        apply(owner, inventory, Pets.welcome(inventory, clock.instant(), templates::findById));
    }

    /** Le joueur a vaincu ces monstres (espèce, nombre). */
    public void monstersDefeated(CharacterId owner, Map<Integer, Integer> defeated) {
        Inventory inventory = inventories.of(owner);
        apply(owner, inventory, Pets.devour(inventory, defeated));
    }

    /** Le joueur a perdu un combat, hors défi. */
    public void fightLost(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        apply(owner, inventory, Pets.loseFight(inventory, templates::findById));
    }

    private void apply(CharacterId owner, Inventory inventory, Pets.Outcome outcome) {
        inventories.apply(owner, inventory, outcome.changes());
        presence.find(owner).ifPresent(player -> outcome.reactions().forEach(reaction ->
                player.connection().notify(new ItemNotification.PetReacted(reaction))));
    }
}
