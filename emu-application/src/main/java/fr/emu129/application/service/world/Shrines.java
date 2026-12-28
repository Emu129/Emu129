package fr.emu129.application.service.world;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.SourceGift;
import fr.emu129.domain.scene.SceneryTouch;

/** La fresque et la statue de la Source : les toucher fait avancer une quête, et la statue accorde un don. */
public final class Shrines {

    /** De quoi laisser passer l'heure exacte. */
    private static final Duration EXPIRY_MARGIN = Duration.ofSeconds(1);

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final FightScheduler scheduler;
    private final Lives lives;
    private final Clock clock;
    private final RandomGenerator random;
    private volatile BiConsumer<CharacterId, Integer> objectives = (character, objectiveId) -> { };

    public Shrines(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository templates,
                   FightScheduler scheduler, Lives lives, Clock clock, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** @param completion remplit un objectif de quête, si le joueur en est là */
    public void completeObjectivesWith(BiConsumer<CharacterId, Integer> completion) {
        objectives = Objects.requireNonNull(completion, "completion");
    }

    void touched(CharacterId characterId, SceneryTouch.Shrine shrine) {
        shrine.objectiveId().ifPresent(objectiveId -> objectives.accept(characterId, objectiveId));
        if (!shrine.giftIds().isEmpty()) {
            grant(characterId, shrine.giftIds());
        }
    }

    /** Un seul don à la fois : il faut attendre la fin du premier pour en recevoir un autre. */
    private void grant(CharacterId characterId, List<Integer> giftIds) {
        refresh(characterId);
        Inventory inventory = inventories.of(characterId);
        Optional<Duration> left = SourceGift.remaining(inventory, clock.instant());
        if (left.isPresent()) {
            tell(characterId, "La Source vous a déjà accordé un don : il se dissipera dans "
                    + SourceGift.minutesLeft(left.get()) + " min.");
            return;
        }
        ItemTemplate gift = templates.findById(giftIds.get(random.nextInt(giftIds.size()))).orElseThrow();
        inventories.apply(characterId, inventory,
                List.of(new InventoryChange.Created(SourceGift.grant(gift, clock.instant()))));
        tell(characterId, "La Source vous accorde le " + gift.name() + ".");
        scheduler.schedule(EXPIRY_MARGIN.plus(SourceGift.remaining(inventories.of(characterId), clock.instant())
                .orElse(Duration.ZERO)), () -> refresh(characterId));
    }

    /** Met à jour le temps d'un don et le retire s'il est fini ; en plein combat, il attend le retour sur la carte. */
    public void refresh(CharacterId characterId) {
        if (presence.find(characterId).filter(player -> !player.fighting()).isPresent()) {
            Inventory inventory = inventories.of(characterId);
            Inventory after = inventories.apply(characterId, inventory,
                    SourceGift.update(inventory, clock.instant()));
            if (inventory.equippedIn(EquipmentSlot.SOURCE_GIFT).isPresent()
                    && after.equippedIn(EquipmentSlot.SOURCE_GIFT).isEmpty()) {
                tell(characterId, "Le don de la Source s'est dissipé.");
            }
        }
    }

    /** Il retrouve sa carte après un combat : le Don Émeraude lui rend de la vie. */
    public void backFromFight(CharacterId characterId) {
        if (lives.heal(characterId, SourceGift.healingOf(inventories.of(characterId))) > 0) {
            inventories.showSheet(characterId);
        }
    }

    private void tell(CharacterId characterId, String text) {
        presence.find(characterId).map(OnlinePlayer::connection)
                .ifPresent(connection -> connection.notify(new ChatNotification.Information(text)));
    }
}
