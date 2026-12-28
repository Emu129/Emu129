package fr.emu129.domain.calendar;

import java.util.Objects;

/**
 * Un masque d'apparat qui, posé sur une coiffe pendant son événement, attire parfois un cadeau.
 *
 * @param oneIn un cadeau tous les tant de combats gagnés, en moyenne
 */
public record LuckyMask(int templateId, WorldEvent event, int giftTemplateId, int oneIn) {

    public LuckyMask {
        Objects.requireNonNull(event, "event");
        if (oneIn <= 0) {
            throw new IllegalArgumentException("Odds must be positive: " + oneIn);
        }
    }
}
