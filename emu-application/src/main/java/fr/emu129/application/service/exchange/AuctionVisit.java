package fr.emu129.application.service.exchange;

import java.util.OptionalInt;

import fr.emu129.domain.auction.AuctionHouse;

/** Fenêtre d'un hôtel de vente ouverte par un joueur, et ce qu'il y regarde. */
final class AuctionVisit implements ExchangeService.Activity {

    private final AuctionHouse house;
    private final boolean selling;
    private OptionalInt browsedType = OptionalInt.empty();
    private OptionalInt browsedTemplate = OptionalInt.empty();

    AuctionVisit(AuctionHouse house, boolean selling) {
        this.house = house;
        this.selling = selling;
    }

    AuctionHouse house() {
        return house;
    }

    boolean selling() {
        return selling;
    }

    void browseType(int typeId) {
        browsedType = OptionalInt.of(typeId);
        browsedTemplate = OptionalInt.empty();
    }

    void browseTemplate(int templateId) {
        browsedTemplate = OptionalInt.of(templateId);
    }

    boolean showsType(int typeId) {
        return browsedType.isPresent() && browsedType.getAsInt() == typeId;
    }

    boolean showsTemplate(int templateId) {
        return browsedTemplate.isPresent() && browsedTemplate.getAsInt() == templateId;
    }
}
