package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * L'arme qu'un personnage porte, telle qu'il s'en sert en combat : en 1.29, un coup d'arme se joue comme un sort
 * (voir {@link #asSpellLevel}) dont les effets sont ceux de l'objet porté, forgemagie comprise.
 *
 * <p>Dégâts : chaque effet de dégâts, de vol de vie ou de soin est multiplié par l'habileté du porteur avec ce type
 * d'arme (90 % par défaut, 95 ou 100 % pour les armes de prédilection de sa classe), plus ses maîtrises (effet 165).
 * Un coup critique ajoute d'abord le bonus de coup critique de l'arme. Zones : le bâton touche aussi les deux cases
 * de part et d'autre de la cible, le marteau la croix autour d'elle ; les autres armes, la cible seule. Le porteur
 * n'est jamais touché par sa propre arme.
 *
 * @param templateId modèle de l'objet
 * @param typeId     type d'objet du client (2 arc, 3 baguette, 4 bâton, 5 dague, 6 épée, 7 marteau, 8 pelle,
 *                   19 hache…)
 * @param effects    effets de l'exemplaire porté ; seuls les effets d'arme comptent (voir {@link #isWeaponEffect})
 */
public record Weapon(int templateId, int typeId, WeaponStats stats, List<ItemEffect> effects) {

    /** Le coup d'arme, comme le coup de poing (sort 0), n'a pas de numéro de sort à lui. */
    public static final int SPELL_ID = 0;

    public static final int BOW = 2;
    public static final int WAND = 3;
    public static final int STAFF = 4;
    public static final int DAGGER = 5;
    public static final int SWORD = 6;
    public static final int HAMMER = 7;
    public static final int SHOVEL = 8;
    public static final int AXE = 19;

    /** Habileté avec une arme qui n'est pas de prédilection pour la classe. */
    public static final int DEFAULT_ABILITY = 90;

    private static final int PERCENT = 100;
    private static final int FAVOURITE = 100;
    private static final int SECOND_CHOICE = 95;

    /**
     * Armes de prédilection de chaque classe : 100 % puis 95 % des dégâts (données d'Araknemu, émulateur 1.29) ;
     * le Sacrieur n'en a pas.
     */
    private static final Map<Breed, Map<Integer, Integer>> ABILITIES = Map.ofEntries(
            Map.entry(Breed.FECA, Map.of(STAFF, FAVOURITE, WAND, SECOND_CHOICE)),
            Map.entry(Breed.OSAMODAS, Map.of(HAMMER, FAVOURITE, STAFF, SECOND_CHOICE)),
            Map.entry(Breed.ENUTROF, Map.of(SHOVEL, FAVOURITE, HAMMER, SECOND_CHOICE)),
            Map.entry(Breed.SRAM, Map.of(DAGGER, FAVOURITE, BOW, SECOND_CHOICE)),
            Map.entry(Breed.XELOR, Map.of(HAMMER, FAVOURITE, WAND, SECOND_CHOICE)),
            Map.entry(Breed.ECAFLIP, Map.of(SWORD, FAVOURITE, DAGGER, SECOND_CHOICE)),
            Map.entry(Breed.ENIRIPSA, Map.of(WAND, FAVOURITE, STAFF, SECOND_CHOICE)),
            Map.entry(Breed.IOP, Map.of(SWORD, FAVOURITE, HAMMER, SECOND_CHOICE)),
            Map.entry(Breed.CRA, Map.of(BOW, FAVOURITE, DAGGER, SECOND_CHOICE)),
            Map.entry(Breed.SADIDA, Map.of(STAFF, FAVOURITE, WAND, SECOND_CHOICE)),
            Map.entry(Breed.SACRIER, Map.of()),
            Map.entry(Breed.PANDAWA, Map.of(AXE, FAVOURITE, STAFF, SECOND_CHOICE)));

    public Weapon {
        Objects.requireNonNull(stats, "stats");
        effects = List.copyOf(effects);
    }

    /** Pourcentage des dégâts de ce type d'arme pour cette classe, avant maîtrise. */
    public static int ability(Breed breed, int typeId) {
        return ABILITIES.getOrDefault(breed, Map.of()).getOrDefault(typeId, DEFAULT_ABILITY);
    }

    /** Effets que l'arme applique en frappant : vols de vie, dégâts, soins, retraits de PA ou de PM, vol de kamas. */
    public static boolean isWeaponEffect(int effectId) {
        return switch (effectId) {
            case 81, 84, 91, 92, 93, 94, 95, 96, 97, 98, 99, 100, 101, 108, 127, 130 -> true;
            default -> false;
        };
    }

    /** Effets que l'habileté, les maîtrises et le bonus de coup critique augmentent. */
    static boolean isBoostable(int effectId) {
        return effectId == 81 || effectId == 108 || effectId >= 91 && effectId <= 100;
    }

    /** Zone des coups de ce type d'arme. */
    public AreaOfEffect area() {
        return switch (typeId) {
            case STAFF -> new AreaOfEffect('T', 1);
            case HAMMER -> new AreaOfEffect('X', 1);
            default -> AreaOfEffect.SINGLE_CELL;
        };
    }

    /**
     * Le coup, comme un niveau de sort : coût, portée, taux, et effets normaux et critiques.
     *
     * @param abilityPercent habileté totale (classe et maîtrises), en pourcentage des dégâts de l'arme
     */
    public SpellLevel asSpellLevel(int abilityPercent) {
        return asSpellLevel(abilityPercent, 0);
    }

    /** @param discount PA que le coup coûte en moins ; il en coûte toujours au moins un */
    SpellLevel asSpellLevel(int abilityPercent, int discount) {
        int ability = Math.max(0, abilityPercent);
        List<SpellEffect> normal = new ArrayList<>();
        List<SpellEffect> critical = new ArrayList<>();
        for (ItemEffect effect : effects) {
            if (isWeaponEffect(effect.effectId())) {
                normal.add(effect(effect, ability, 0));
                critical.add(effect(effect, ability, stats.criticalHitBonus()));
            }
        }
        return new SpellLevel(SPELL_ID, 1, 0,
                Math.max(Math.min(1, stats.actionPoints()), stats.actionPoints() - discount),
                new SpellLevel.CastRange(stats.minRange(), stats.maxRange(), false, stats.lineOnly(),
                        stats.lineOfSight(), false),
                stats.criticalHitRate(), stats.criticalFailureRate(), true, SpellLevel.CastLimits.NONE, normal,
                critical, Set.of(), Set.of());
    }

    private SpellEffect effect(ItemEffect effect, int ability, int criticalBonus) {
        int min = effect.min();
        int max = effect.max();
        if (isBoostable(effect.effectId())) {
            min = boosted(min, ability, criticalBonus);
            max = boosted(max, ability, criticalBonus);
        }
        return new SpellEffect(effect.effectId(), min, max, 0, 0, 0, "", area(),
                new EffectTargets(EffectTargets.NOT_CASTER));
    }

    private static int boosted(int base, int ability, int criticalBonus) {
        if (base == 0) {
            return 0;
        }
        return Math.max(1, (base + criticalBonus) * ability / PERCENT);
    }
}
