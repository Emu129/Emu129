package fr.emu129.application.service.exchange;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.ItemId;

/** Un atelier partagé par un artisan et son client, proposé puis ouvert une fois accepté. */
final class JointCraft implements ExchangeService.Activity {

    private final CharacterId initiator;
    private final CharacterId crafter;
    private final CharacterId client;
    private final int skillId;
    private final int slots;
    /** L'établi d'une forgemagie ; nul pour une fabrication. */
    private final ForgeBench bench;
    private boolean open;
    private TradeOffer crafterIngredients = TradeOffer.EMPTY;
    private TradeOffer clientIngredients = TradeOffer.EMPTY;
    private final Map<CraftPayment, TradeOffer> payments = new EnumMap<>(CraftPayment.class);
    private boolean crafterReady;
    private boolean clientReady;
    private int quantity = 1;
    private boolean signed;
    /** La série en cours ; nul en dehors. */
    private CraftLoop loop;

    JointCraft(CharacterId initiator, CharacterId crafter, CharacterId client, int skillId, int slots, ForgeBench bench) {
        this.initiator = initiator;
        this.crafter = crafter;
        this.client = client;
        this.skillId = skillId;
        this.slots = slots;
        this.bench = bench;
    }

    @Override
    public Optional<CharacterId> partner(CharacterId side) {
        return Optional.of(partnerOf(side));
    }

    CharacterId partnerOf(CharacterId side) {
        return side.equals(crafter) ? client : crafter;
    }

    CharacterId initiator() {
        return initiator;
    }

    CharacterId crafter() {
        return crafter;
    }

    CharacterId client() {
        return client;
    }

    int skillId() {
        return skillId;
    }

    int slots() {
        return slots;
    }

    Optional<ForgeBench> bench() {
        return Optional.ofNullable(bench);
    }

    boolean isOpen() {
        return open;
    }

    void open() {
        open = true;
    }

    TradeOffer ingredientsOf(CharacterId side) {
        return side.equals(crafter) ? crafterIngredients : clientIngredients;
    }

    void setIngredients(CharacterId side, TradeOffer offer) {
        if (side.equals(crafter)) {
            crafterIngredients = offer;
        } else {
            clientIngredients = offer;
        }
    }

    TradeOffer payment(CraftPayment payment) {
        return payments.getOrDefault(payment, TradeOffer.EMPTY);
    }

    void setPayment(CraftPayment payment, TradeOffer offer) {
        payments.put(payment, offer);
    }

    /** Exemplaires de cet objet que le joueur a déjà posés, ingrédients et paiements compris. */
    int placed(CharacterId side, ItemId id) {
        int ingredients = ingredientsOf(side).quantityOf(id);
        return side.equals(client) ? ingredients + payment(CraftPayment.ALWAYS).quantityOf(id)
                + payment(CraftPayment.ON_SUCCESS).quantityOf(id) : ingredients;
    }

    /** Tout ce que le joueur a posé, pour vérifier qu'il le possède encore. */
    TradeOffer everythingFrom(CharacterId side) {
        TradeOffer all = ingredientsOf(side);
        if (side.equals(client)) {
            for (CraftPayment payment : CraftPayment.values()) {
                TradeOffer offer = payment(payment);
                for (Map.Entry<ItemId, Integer> item : offer.items().entrySet()) {
                    all = all.adding(item.getKey(), item.getValue(), Integer.MAX_VALUE);
                }
                all = all.withKamas(all.kamas() + offer.kamas());
            }
        }
        return all;
    }

    /** Table rase pour la recette suivante. */
    void clear() {
        crafterIngredients = TradeOffer.EMPTY;
        clientIngredients = TradeOffer.EMPTY;
        payments.clear();
        quantity = 1;
    }

    int quantity() {
        return quantity;
    }

    void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    boolean isSigned() {
        return signed;
    }

    void setSigned(boolean signed) {
        this.signed = signed;
    }

    CraftLoop loop() {
        return loop;
    }

    void setLoop(CraftLoop loop) {
        this.loop = loop;
    }

    boolean isReady(CharacterId side) {
        return side.equals(crafter) ? crafterReady : clientReady;
    }

    void setReady(CharacterId side, boolean ready) {
        if (side.equals(crafter)) {
            crafterReady = ready;
        } else {
            clientReady = ready;
        }
    }

    boolean areBothReady() {
        return crafterReady && clientReady;
    }
}
