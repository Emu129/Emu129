package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.Pets;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.ItemResponse;

/** Traduit pour le client : ce qui change dans l'inventaire du joueur : objets, kamas, pods, familiers. */
final class ItemNotificationTranslator {

    /** « Tu as obtenu %1 × %2 » (quantité~modèle). */
    static final String ITEMS_RECEIVED = "021";
    /** « Votre arme vient de se dématérialiser entre votre mains. » */
    static final String WEAPON_VANISHED = "160";
    /** « Tu as gagné %1 kamas ». */
    static final String KAMAS_RECEIVED = "045";
    /** « Tu as perdu %1 '%2'. » */
    static final String ITEMS_GIVEN = "022";
    static final String WEAPON_RELEASED = "078";
    static final String SHIELD_RELEASED = "079";

    private final MessageSink sink;

    ItemNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(ItemNotification notification) {
        switch (notification) {
            case ItemNotification.ItemAdded added -> sink.send(new ItemResponse.ItemAdded(
                    InGameMapper.toItem(added.item())));
            case ItemNotification.ItemQuantityChanged changed -> sink.send(new ItemResponse.ItemQuantityChanged(
                    changed.itemId().value(), changed.quantity()));
            case ItemNotification.ItemMoved moved -> sink.send(new ItemResponse.ItemMoved(moved.itemId().value(),
                    InGameMapper.positionOf(moved.slot())));
            case ItemNotification.ItemRemoved removed ->
                    sink.send(new ItemResponse.ItemRemoved(removed.itemId().value()));
            case ItemNotification.ItemChanged changed ->
                    sink.send(new ItemResponse.ItemChanged(InGameMapper.toItem(changed.item())));
            case ItemNotification.ItemSetChanged changed -> sink.send(InGameMapper.toItemSet(changed));
            case ItemNotification.SpellBoosted boosted -> sink.send(new CharacterResponse.GearSpellBoost(
                    boosted.boost().effectId(), boosted.boost().spellId(), boosted.boost().value()));
            case ItemNotification.ItemsReceived received -> sink.send(new ChatResponse.InfoMessage(ITEMS_RECEIVED,
                    received.quantity() + "~" + received.templateId()));
            case ItemNotification.FavoriteItemKept kept -> sink.send(new ChatResponse.InfoMessage(
                    InventoryHandler.FAVORITE_ITEM_MESSAGE_ID, ""));
            case ItemNotification.ItemsGiven given -> sink.send(new ChatResponse.InfoMessage(ITEMS_GIVEN,
                    given.quantity() + "~" + given.templateId()));
            case ItemNotification.KamasReceived received ->
                    sink.send(new ChatResponse.InfoMessage(KAMAS_RECEIVED, String.valueOf(received.amount())));
            case ItemNotification.PodsChanged pods -> sink.send(new CharacterResponse.Pods(pods.used(), pods.max()));
            case ItemNotification.PetReacted reacted -> sink.send(new ChatResponse.InfoMessage(
                    petMessage(reacted.reaction()), ""));
            case ItemNotification.WeaponVanished vanished ->
                    sink.send(new ChatResponse.InfoMessage(WEAPON_VANISHED, ""));
            case ItemNotification.HandsFreed freed -> sink.send(new ChatResponse.InfoMessage(
                    freed.released() == ItemSuperType.SHIELD ? SHIELD_RELEASED : WEAPON_RELEASED, ""));
            case ItemNotification.KennelOpened opened ->
                    sink.send(new ExchangeResponse.PetTableOpened(opened.npcActorId()));
            case ItemNotification.PetResurrectionOpened opened ->
                    sink.send(new ExchangeResponse.PetTableOpened(opened.npcActorId()));
        }
    }

    /** Messages du client sur les familiers : INFOS_25 à 32 (0xx), ERROR_50 à 54 (1xx). */
    private static String petMessage(Pets.Reaction reaction) {
        return switch (reaction) {
            case HAPPY -> "025";
            case NOT_HUNGRY -> "026";
            case INDIGESTION -> "027";
            case RECOVERED -> "028";
            case SLIMMED -> "030";
            case STUFFED_WHILE_LEAN -> "031";
            case ENJOYED -> "032";
            case FORGOTTEN -> "150";
            case FORGOTTEN_WHILE_FAT -> "151";
            case FORGOTTEN_WHILE_LEAN -> "152";
            case DIED -> "154";
        };
    }
}
