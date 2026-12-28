package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.monster.SummonedMonster;

/**
 * L'incarnation d'une arme (Tourmenteurs, armes des bandits Magik Riktus) : qui la porte prend son allure et ses sorts
 * à la place des siens. L'arme gagne l'expérience des combats de son porteur, jusqu'au niveau 50.
 *
 * @param weaponTemplateId modèle de l'arme
 * @param gfxId            dessin de l'incarnation
 * @param spellIds         ses sorts, dans l'ordre de la barre
 * @param body             monstre dont il prend la vie, les points et les forces ; vide s'il garde les siens
 * @param experience       expérience qu'il faut à l'arme pour chaque niveau
 */
public record Incarnation(int weaponTemplateId, int gfxId, List<Integer> spellIds,
                          Optional<SummonedMonster> body, ExperienceTable experience) {

    public static final int MAX_LEVEL = 50;
    /** « Niveau : … », sur l'arme. */
    public static final int LEVEL_EFFECT = 962;

    private static final int LEVELS_PER_SPELL_LEVEL = 10;

    public Incarnation {
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(experience, "experience");
        spellIds = List.copyOf(spellIds);
        if (weaponTemplateId <= 0 || gfxId <= 0) {
            throw new IllegalArgumentException("Invalid incarnation: " + weaponTemplateId + "/" + gfxId);
        }
    }

    public Incarnation(int weaponTemplateId, int gfxId, List<Integer> spellIds, ExperienceTable experience) {
        this(weaponTemplateId, gfxId, spellIds, Optional.empty(), experience);
    }

    /** L'arme a-t-elle déjà un niveau ? Non si elle n'a encore jamais été portée. */
    public static boolean isAwake(Item weapon) {
        return weapon.effects().stream().anyMatch(effect -> effect.effectId() == LEVEL_EFFECT);
    }

    public static long experienceOf(Item weapon) {
        return weapon.effects().stream()
                .filter(effect -> effect.effectId() == ItemEffect.INCARNATION_EXPERIENCE)
                .mapToLong(ItemEffect::min).findFirst().orElse(0);
    }

    public int levelOf(Item weapon) {
        return levelFor(experienceOf(weapon));
    }

    /** Les sorts de l'incarnation : tous au niveau 1 d'abord, un niveau de plus tous les dix niveaux de l'arme. */
    public Spellbook spellbookOf(Item weapon) {
        int spellLevel = 1 + levelOf(weapon) / LEVELS_PER_SPELL_LEVEL;
        List<SpellSlot> slots = new ArrayList<>();
        for (int spellId : spellIds) {
            slots.add(new SpellSlot(spellId, spellLevel, slots.size() + 1));
        }
        return new Spellbook(slots);
    }

    /**
     * Les effets de l'arme une fois cette expérience gagnée. Ses bonus grandissent avec son niveau, de rien ou presque
     * jusqu'au plus haut de la fourchette du modèle au niveau 50 ; ses dégâts ne changent pas.
     */
    public List<ItemEffect> gaining(Item weapon, long gained) {
        long total = Math.min(experienceOf(weapon) + Math.max(0, gained), experienceCap());
        int level = levelFor(total);
        List<ItemEffect> effects = new ArrayList<>(weapon.template().effects().stream()
                .map(effect -> scaled(effect, level)).toList());
        weapon.effects().stream().filter(effect -> !isRewritten(weapon, effect)).forEach(effects::add);
        effects.add(ItemEffect.fixed(LEVEL_EFFECT, level));
        effects.add(ItemEffect.fixed(ItemEffect.INCARNATION_EXPERIENCE, Math.toIntExact(total)));
        return List.copyOf(effects);
    }

    private long experienceCap() {
        return experience.isEmpty() ? 0 : experience.floorOf(new Level(Math.min(MAX_LEVEL, experience.size())));
    }

    private int levelFor(long total) {
        return Math.min(MAX_LEVEL, experience.levelFor(total).value());
    }

    private static boolean isRewritten(Item weapon, ItemEffect effect) {
        return effect.effectId() == LEVEL_EFFECT || effect.effectId() == ItemEffect.INCARNATION_EXPERIENCE
                || weapon.template().effects().stream().anyMatch(own -> own.effectId() == effect.effectId());
    }

    private static ItemEffect scaled(ItemEffect effect, int level) {
        if (effect.isFixed() || StatEffect.fromEffectId(effect.effectId()).isEmpty()) {
            return effect;
        }
        return ItemEffect.fixed(effect.effectId(), Math.max(effect.min(), effect.max() * level / MAX_LEVEL));
    }
}
