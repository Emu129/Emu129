package fr.emu129.application.service.exchange;

import java.time.Instant;
import java.util.Optional;

import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.Kennel;
import fr.emu129.domain.item.LivingItems;

/** Comptoir du chanil ouvert : le familier ou le certificat posé, la somme proposée, et ce que le gardien en dit. */
final class KennelDesk implements ExchangeService.Activity {

    private final int npcActorId;
    private Optional<Item> brought = Optional.empty();
    private Optional<Kennel.Offer> offer = Optional.empty();
    private long kamas;
    private boolean agreed;

    KennelDesk(int npcActorId) {
        this.npcActorId = npcActorId;
    }

    int npcActorId() {
        return npcActorId;
    }

    Optional<Item> brought() {
        return brought;
    }

    Optional<Kennel.Offer> offer() {
        return offer;
    }

    /** Pose cet objet si la place est libre et si le gardien en veut ; faux sinon. */
    boolean bring(Item item, Instant now, LivingItems.TemplateLookup templates) {
        if (brought.isPresent()) {
            return false;
        }
        offer = Kennel.offerFor(item, now, templates);
        brought = offer.map(accepted -> item);
        return brought.isPresent();
    }

    void takeBack() {
        brought = Optional.empty();
        offer = Optional.empty();
    }

    void pay(long amount) {
        kamas = amount;
    }

    /** Le gardien a ce qu'il demande. */
    boolean isPaid() {
        return offer.filter(asked -> kamas >= asked.price()).isPresent();
    }

    /** Ce que le gardien a montré au joueur : vrai s'il a posé ce qu'il rend. */
    boolean agreed() {
        return agreed;
    }

    void agree(boolean now) {
        agreed = now;
    }
}
