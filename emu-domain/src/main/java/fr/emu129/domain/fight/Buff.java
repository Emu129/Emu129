package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.spell.SpellEffect;

/**
 * Un effet de sort qui dure sur un combattant : bonus ou malus, poison, armure, renvoi de dommages ou état.
 *
 * <p>La durée se compte en tours du combattant qui le porte : elle baisse d'un à la fin de chacun de ses
 * tours, et l'effet s'en va à 0. Un effet posé pendant le tour de celui qui le reçoit compte un tour de plus,
 * pour ne pas perdre ce tour-là.
 *
 * @param casterId       qui l'a posé
 * @param source         l'effet de sort d'origine, pour l'afficher au client
 * @param remainingTurns tours restants ; -1 pour jusqu'à la fin du combat
 */
public record Buff(long casterId, int spellId, SpellEffect source, int remainingTurns, Effect effect) {

    public static final int FOREVER = -1;

    public Buff {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(effect, "effect");
    }

    public int effectId() {
        return source.effectId();
    }

    /** Un tour de moins (rien ne change pour un effet sans fin). */
    Buff elapsed() {
        return remainingTurns == FOREVER ? this
                : new Buff(casterId, spellId, source, remainingTurns - 1, effect);
    }

    boolean expired() {
        return remainingTurns != FOREVER && remainingTurns <= 0;
    }

    /** Ce que fait l'effet tant qu'il dure. */
    public sealed interface Effect {

        /** Une valeur du combattant change de {@code amount}, rendue quand l'effet s'en va. */
        record Modifier(Statistic statistic, int amount) implements Effect {
            public Modifier {
                Objects.requireNonNull(statistic, "statistic");
            }
        }

        /**
         * Dégâts (ou soins) au début de chacun des tours du porteur, calculés avec les caractéristiques du lanceur
         * au moment du sort.
         *
         * @param element élément des dégâts ; vide pour des soins
         */
        record Poison(Optional<Element> element, FighterStats casterStats) implements Effect {
            public Poison {
                Objects.requireNonNull(element, "element");
                Objects.requireNonNull(casterStats, "casterStats");
            }
        }

        /**
         * Chaque coup reçu est réduit de {@code value}, augmentée d'autant de pour cent que la moitié de
         * l'intelligence plus la moitié de la caractéristique de l'élément du coup.
         *
         * @param elements les éléments dont elle protège
         * @param stats    caractéristiques de celui dont elle dépend, au moment du sort
         */
        record Armor(int value, Set<Element> elements, FighterStats stats) implements Effect {

            public static final Set<Element> EVERY_ELEMENT = Set.of(Element.values());

            public Armor {
                elements = Set.copyOf(elements);
                Objects.requireNonNull(stats, "stats");
            }

            /** Ce qu'elle retire à un coup de cet élément. */
            public int against(Element element) {
                if (!elements.contains(element)) {
                    return 0;
                }
                int percent = Math.max(0, stats.intelligence()) / 2 + Math.max(0, element.boost(stats)) / 2;
                return value * (100 + percent) / 100;
            }

            public boolean coversEverything() {
                return elements.containsAll(EVERY_ELEMENT);
            }

            /** La réduction que le client affiche : celle du premier élément dont elle protège. */
            public int shown() {
                return elements.stream().sorted().findFirst().map(this::against).orElse(0);
            }
        }

        /** Renvoie jusqu'à {@code amount} des dommages reçus d'un sort à celui qui l'a lancé. */
        record Reflect(int amount) implements Effect {
        }

        /** Le porteur est dans cet état (saoul, enraciné…), ce qui permet ou interdit certains sorts. */
        record State(int stateId) implements Effect {
        }

        /**
         * Le porteur apprivoise les montures : {@code percent} s'ajoute à ses chances d'en capturer une, et la
         * dragodinde qu'il chevauche gagne autant de pour cent d'expérience de plus.
         */
        record Taming(int percent) implements Effect {
        }

        /** Le porteur retient les âmes : {@code percent} s'ajoute aux chances de sa pierre d'âme. */
        record SoulCapture(int percent) implements Effect {
        }

        /** Invisible : les monstres ne le voient plus, et ne le visent plus. */
        record Invisible() implements Effect {
        }

        /** Les dommages du porteur sont multipliés par {@code factor}. */
        record DamageMultiplier(int factor) implements Effect {
        }

        /**
         * Proie : les coups que reçoit le porteur font {@code percent} % de dommages en plus.
         *
         * @param onlyOne son lanceur ne peut pas en marquer une autre tant que le porteur est debout
         */
        record Prey(int percent, boolean onlyOne) implements Effect {
        }

        /** L'arme du porteur coûte ces PA de moins. */
        record CheaperWeapon(int actionPoints) implements Effect {
        }

        /** Le porteur lance ce sort sur sa case au début ({@code atStart}) ou à la fin de chacun de ses tours. */
        record EveryTurnSpell(int spellId, int grade, boolean atStart) implements Effect {
        }

        /** Le porteur lance ce sort autour de lui, sans jamais cumuler ce qu'il donne. */
        record Aura(int spellId, int grade) implements Effect {
        }

        /** Les coups de poing du porteur font {@code percent} % de leurs dommages. */
        record StrongFists(int percent) implements Effect {
        }

        /** Le sort qui a posé cet effet fait {@code percent} % de dommages en plus. */
        record SpellCharge(int percent) implements Effect {
        }

        /** Chaque coup donné au contact ajoute {@code damage} aux dommages du porteur jusqu'à la fin de son tour. */
        record Rage(int damage) implements Effect {
        }

        /** À la fin du tour du porteur, ce sort part sur cette case. */
        record DelayedSpell(int spellId, int grade, int cellId) implements Effect {
        }

        /** Chaque soin que donne le porteur ajoute {@code damage} dommages, à qui il soigne ou à lui-même. */
        record HealingGift(int damage, boolean toHealed) implements Effect {
        }

        /** Chaque soin que reçoit le porteur lui fait {@code damage} dommages, comme un sort de celui qui l'a posé. */
        record HealingBurn(int damage, Element element) implements Effect {
        }

        /** Les prochains dommages que reçoit le porteur ne lui font rien, puis l'effet s'en va. */
        record Shelter() implements Effect {
        }

        /** À la fin de son tour, le porteur revient sur cette case si elle est libre. */
        record ReturnAtTurnEnd(int cellId) implements Effect {
        }

        /** Chaque sort lancé fait tirer une carte au porteur, jusqu'à {@code hand} en main. */
        record CardDraw(int hand) implements Effect {
        }

        /** Une carte en main. */
        record Card(int suit) implements Effect {

            public static final int SUITS = 4;
            /** Effet qui montre une carte au client : ce numéro plus sa couleur, de 1 à 4. */
            static final int SHOWN = 3030;
        }

        /** Les dommages du porteur, une fois calculés, augmentent de {@code percent} %. */
        record FinalDamage(int percent) implements Effect {
        }

        /** Dommages de plus par invocation du porteur encore debout. */
        record DamagePerSummon(int damage) implements Effect {
        }

        /** Pourcentage de dommages en plus par quart de vie perdu. */
        record DamagePerWound(int percent) implements Effect {
        }

        /** Personne ne tacle le porteur. */
        record Untackleable() implements Effect {
        }

        /** Le sort {@code spellId} du porteur fait {@code amount} dommages de plus. */
        record SpellBoost(int spellId, int amount) implements Effect {
        }

        /** Maîtrise : les coups d'arme de ce type font {@code percent} % de dégâts en plus (voir {@link Weapon}). */
        record WeaponMastery(int weaponTypeId, int percent) implements Effect {

            /** Toutes les armes, sans se cumuler avec la maîtrise de l'une d'elles. */
            public static final int EVERY_WEAPON = 0;
        }

        /** Esquive {@code percent} % des coups au contact, en reculant de {@code cells} cases. */
        record Dodge(int percent, int cells) implements Effect {
        }

        /** Renvoie à leur lanceur les sorts de niveau {@code maxGrade} au plus, {@code percent} % du temps. */
        record SpellReflection(int maxGrade, int percent) implements Effect {
        }

        /** Sacrifice : celui qui a posé l'effet encaisse à sa place les dommages des sorts. */
        record Sacrifice() implements Effect {
        }

        /** Érosion : {@code percent} % des dommages reçus sont perdus pour de bon (vie maximale). */
        record Erosion(int percent) implements Effect {
        }

        /**
         * Poison en pourcentage de la vie du lanceur (Peste Noire, Graphiose, Contrecoup) : au début de chacun de
         * ses tours, le porteur perd ce pourcentage de la vie qu'a alors le lanceur.
         */
        record CasterLifePoison(Element element) implements Effect {
            public CasterLifePoison {
                Objects.requireNonNull(element, "element");
            }
        }

        /**
         * Poison de PA : chaque fois que le porteur dépense {@code actionPoints} PA, il perd {@code life} PDV,
         * augmentés de {@code percent} %.
         */
        record ActionPointPoison(int actionPoints, int life, int percent) implements Effect {
        }

        /**
         * Chance d'Ecaflip : {@code percent} % du temps, les dommages reçus sont multipliés par
         * {@code damageFactor} ; sinon le porteur est soigné de {@code healFactor} fois ces dommages.
         */
        record Gamble(int percent, int damageFactor, int healFactor) implements Effect {
        }

        /** Les jets aléatoires du porteur tombent toujours au maximum (ou toujours au minimum). */
        record FixedRolls(boolean maximized) implements Effect {
        }

        /**
         * Châtiment : les dommages reçus deviennent un bonus de la caractéristique {@code statEffectId}, au plus
         * {@code max} en tout, pour {@code turns} tours.
         */
        record Punishment(int statEffectId, int max, int turns) implements Effect {
        }

        /** Le porteur prend l'apparence {@code gfxId}, et retrouve {@code defaultGfxId} quand l'effet s'en va. */
        record Appearance(int gfxId, int defaultGfxId) implements Effect {
        }

        /** Soin sylvestre : qui frappe le porteur est soigné de {@code percent} % des dommages qu'il lui fait. */
        record HealOnAttack(int percent) implements Effect {
        }

        /** Mot Lotof : au début de son tour, le porteur lance le sort {@code spellId} au niveau {@code grade} sur sa case. */
        record TriggeredSpell(int spellId, int grade) implements Effect {
        }
    }
}
