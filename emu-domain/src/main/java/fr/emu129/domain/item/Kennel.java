package fr.emu129.domain.item;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Le chanil : on y laisse un familier contre un certificat, qui garde ses bonus, sa vie et sa faim. Le temps qu'il y
 * passe ne compte pas depuis son dernier repas.
 */
public final class Kennel {

    /** « Reçu le », sur le certificat : le jour où le familier a été confié, en minutes depuis 1970. */
    public static final int RECEIVED_EFFECT = 805;
    /** Ceux à qui le client propose « Déposer/Reprendre un familier » : Arone, Mashino, Oshimo et Tishima. */
    private static final Set<Integer> KEEPERS = Set.of(193, 752, 297, 773);
    private static final int KAMAS_PER_HOUR = 10;

    private Kennel() {
    }

    /**
     * Ce que le gardien rend contre un familier ou un certificat.
     *
     * @param given le certificat du familier confié, ou le familier du certificat rendu
     * @param price ce qu'il demande, en kamas
     */
    public record Offer(ItemDraft given, long price) {
    }

    public static boolean isKeptBy(int npcTemplateId) {
        return KEEPERS.contains(npcTemplateId);
    }

    /** Ce que rend le gardien contre cet objet ; vide si ce n'est ni un familier qu'il garde, ni un certificat. */
    public static Optional<Offer> offerFor(Item item, Instant now, LivingItems.TemplateLookup templates) {
        OptionalInt kept = first(item.effects(), ItemEffect.KENNEL_PET);
        return kept.isPresent() ? withdrawal(item, kept.getAsInt(), now, templates) : deposit(item, now, templates);
    }

    /** Dix kamas par heure depuis son dernier repas, plus un forfait : la puissance qu'il peut atteindre. */
    private static Optional<Offer> deposit(Item pet, Instant now, LivingItems.TemplateLookup templates) {
        return pet.template().diet().filter(diet -> diet.certificateTemplateId().isPresent()).flatMap(diet ->
                templates.find(diet.certificateTemplateId().getAsInt()).map(certificate -> {
                    long hours = lastMeal(pet).stream().mapToLong(minutes -> hoursSince(minutes, now)).findFirst()
                            .orElse(0);
                    List<ItemEffect> effects = new ArrayList<>(pet.effects());
                    effects.add(ItemEffect.fixed(RECEIVED_EFFECT, minutesOf(now)));
                    effects.add(ItemEffect.fixed(ItemEffect.KENNEL_PET, pet.template().id()));
                    return new Offer(new ItemDraft(certificate, 1, Optional.empty(), effects),
                            hours * KAMAS_PER_HOUR + diet.power());
                }));
    }

    /** Dix kamas par heure de garde, plus un kama symbolique. */
    private static Optional<Offer> withdrawal(Item certificate, int petTemplateId, Instant now,
                                              LivingItems.TemplateLookup templates) {
        int received = first(certificate.effects(), RECEIVED_EFFECT).orElse(minutesOf(now));
        int stay = Math.max(0, minutesOf(now) - received);
        return templates.find(petTemplateId).map(pet -> {
            List<ItemEffect> effects = certificate.effects().stream()
                    .filter(effect -> effect.effectId() != RECEIVED_EFFECT
                            && effect.effectId() != ItemEffect.KENNEL_PET)
                    .map(effect -> effect.effectId() == Pets.LAST_MEAL_EFFECT
                            ? ItemEffect.fixed(effect.effectId(), effect.min() + stay) : effect)
                    .toList();
            return new Offer(new ItemDraft(pet, 1, Optional.empty(), effects),
                    hoursSince(received, now) * KAMAS_PER_HOUR + 1);
        });
    }

    private static OptionalInt lastMeal(Item pet) {
        return first(pet.effects(), Pets.LAST_MEAL_EFFECT);
    }

    private static int minutesOf(Instant instant) {
        return Math.toIntExact(instant.getEpochSecond() / 60);
    }

    private static long hoursSince(int minutes, Instant now) {
        return Math.max(0, Duration.between(Instant.ofEpochSecond(minutes * 60L), now).toHours());
    }

    private static OptionalInt first(List<ItemEffect> effects, int effectId) {
        return effects.stream().filter(effect -> effect.effectId() == effectId).mapToInt(ItemEffect::min).findFirst();
    }
}
