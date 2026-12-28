package fr.emu129.application.service.exchange;

import java.util.Objects;
import java.util.stream.Stream;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.job.Forgemagic;

/** Ce que l'atelier partagé et la forgemagie à deux ont en commun : payer l'artisan et prévenir les deux joueurs. */
final class JointCraftRoom {

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final Inventories inventories;

    JointCraftRoom(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /** Ce qu'une recette a donné. */
    record Worked(Workshops.Outcome outcome, PlayerCharacter crafter, PlayerCharacter client) {
    }

    boolean isStillShared(JointCraft craft) {
        return Stream.of(craft.crafter(), craft.client()).allMatch(side -> presence.find(side).isPresent()
                && exchanges.activityOf(side, JointCraft.class).filter(craft::equals).isPresent());
    }

    boolean stillOwns(JointCraft craft, CharacterId side) {
        return inventories.kamasOf(side)
                .filter(kamas -> craft.everythingFrom(side).isCoveredBy(inventories.of(side), kamas))
                .isPresent();
    }

    static boolean hasSucceeded(Workshops.Outcome outcome) {
        return outcome instanceof Workshops.Outcome.Crafted
                || outcome instanceof Workshops.Outcome.Forged forged
                        && forged.outcome() != Forgemagic.Outcome.FAILURE;
    }

    void pay(JointCraft craft, CraftPayment payment) {
        TradeOffer due = craft.payment(payment);
        if (!due.items().isEmpty()) {
            exchanges.receive(craft.crafter(),
                    exchanges.handOver(craft.client(), inventories.of(craft.client()), due));
        }
        if (due.kamas() > 0) {
            inventories.setKamas(craft.client(), inventories.kamasOf(craft.client()).orElseThrow().minus(due.kamas()));
            inventories.setKamas(craft.crafter(), inventories.kamasOf(craft.crafter()).orElseThrow().plus(due.kamas()));
        }
    }

    void report(JointCraft craft, Worked worked) {
        Workshops.Outcome outcome = worked.outcome();
        PlayerCharacter crafter = worked.crafter();
        PlayerCharacter client = worked.client();
        if (outcome instanceof Workshops.Outcome.Forged forged) {
            notifyBoth(craft, new JobNotification.ForgemagicApplied(forged.outcome(), forged.lostPower()));
        }
        if (hasSucceeded(outcome)) {
            Item item = switch (outcome) {
                case Workshops.Outcome.Crafted crafted -> crafted.item();
                case Workshops.Outcome.Forged forged -> forged.item();
                default -> throw new IllegalStateException("Nothing was crafted: " + outcome);
            };
            tell(crafter.id(), new JointCraftEvent.Succeeded(item, client.name(), true));
            tell(client.id(), new JointCraftEvent.Succeeded(item, crafter.name(), false));
            return;
        }
        notifyBoth(craft, switch (outcome) {
            case Workshops.Outcome.Failed failed ->
                    new JobNotification.CraftEnded(JobNotification.CraftResult.FAILED, failed.templateId());
            case Workshops.Outcome.Forged forged -> new JobNotification.CraftEnded(
                    JobNotification.CraftResult.FAILED, forged.item().template().id());
            default -> new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0);
        });
    }

    void tell(CharacterId characterId, JointCraftEvent event) {
        notify(characterId, new JobNotification.JointCraftChanged(event));
    }

    void tellBoth(JointCraft craft, JointCraftEvent event) {
        notifyBoth(craft, new JobNotification.JointCraftChanged(event));
    }

    void notifyBoth(JointCraft craft, GameNotification notification) {
        notify(craft.crafter(), notification);
        notify(craft.client(), notification);
    }

    void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
