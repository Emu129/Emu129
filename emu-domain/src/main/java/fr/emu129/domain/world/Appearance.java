package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Allure d'un personnage posée par un maître du jeu, une potion ou une malédiction, au plus le temps de sa connexion :
 * un autre dessin (celui d'un monstre, d'un PNJ ou d'un objet, par son numéro de gfx) et une taille en pourcentage.
 *
 * @param morph dessin à la place de celui de la classe ; vide pour garder le sien
 * @param scale taille, 100 pour la normale
 * @param end   ce qui rend au personnage son propre dessin
 */
public record Appearance(OptionalInt morph, int scale, End end) {

    /** Ce qui met fin à une transformation, en plus de la déconnexion. */
    public enum End {
        /** Rien d'autre : allure donnée par un maître du jeu. */
        LOGOUT,
        /** Le prochain combat (« le moindre choc vous fera redevenir normal »). */
        FIGHT,
        /** Le premier pas, ou un combat (« si vous bougez, vous reprendrez votre apparence normale »). */
        STEP,
        /** L'arme qui l'incarne, quand il l'enlève : ni potion ni malédiction ne cache l'incarnation. */
        WEAPON,
        /** La malédiction d'un monstre, au bout de quelques combats : aucune potion ne la cache. */
        CURSE,
        /** La rosissure de Ballotin le Bouftou, de même : il garde son dessin, en rose. */
        BLUSH
    }

    /** Dessin vide du client : le personnage est camouflé aux yeux des autres. */
    public static final int HIDDEN_GFX = 9900;

    public static final int NORMAL_SCALE = 100;
    public static final int MIN_SCALE = 10;
    public static final int MAX_SCALE = 500;
    public static final Appearance NORMAL = new Appearance(OptionalInt.empty(), NORMAL_SCALE);

    public Appearance {
        Objects.requireNonNull(morph, "morph");
        Objects.requireNonNull(end, "end");
        if (scale < MIN_SCALE || scale > MAX_SCALE) {
            throw new IllegalArgumentException("Scale out of range: " + scale);
        }
        if (morph.isPresent() && morph.getAsInt() <= 0) {
            throw new IllegalArgumentException("Invalid morph: " + morph.getAsInt());
        }
    }

    public Appearance(OptionalInt morph, int scale) {
        this(morph, scale, End.LOGOUT);
    }

    public Appearance morphedInto(int gfxId) {
        return morphedInto(gfxId, End.LOGOUT);
    }

    public Appearance morphedInto(int gfxId, End until) {
        boolean kept = (incarnated() || cursed()) && until != End.LOGOUT;
        return kept ? this : new Appearance(OptionalInt.of(gfxId), scale, until);
    }

    /** L'allure d'une incarnation, tant que l'arme est portée. */
    public Appearance incarnatedAs(int gfxId) {
        return new Appearance(OptionalInt.of(gfxId), scale, End.WEAPON);
    }

    /** L'allure du monstre qui l'a maudit ; une incarnation passe avant elle. */
    public Appearance cursedAs(int gfxId) {
        return incarnated() ? this : new Appearance(OptionalInt.of(gfxId), scale, End.CURSE);
    }

    /** L'allure de celui qui a attrapé la rosissure. */
    public Appearance blushing() {
        return incarnated() ? this : new Appearance(OptionalInt.empty(), scale, End.BLUSH);
    }

    /** On le voit en rose, le temps de la rosissure. */
    public boolean isBlushing() {
        return end == End.BLUSH;
    }

    /** Son allure une fois la malédiction levée. */
    public Appearance uncursed() {
        return cursed() ? revealed() : this;
    }

    private boolean cursed() {
        return end == End.CURSE || end == End.BLUSH;
    }

    public boolean incarnated() {
        return end == End.WEAPON;
    }

    public Appearance scaledTo(int percent) {
        return new Appearance(morph, percent, end);
    }

    /** Caché, ou pris pour un objet : une potion de remouflage le révèle. */
    public boolean camouflaged() {
        return end == End.STEP || hidden();
    }

    public boolean hidden() {
        return morph.equals(OptionalInt.of(HIDDEN_GFX));
    }

    /** Son allure après un pas. */
    public Appearance afterStep() {
        return end == End.STEP ? revealed() : this;
    }

    /** Son allure une fois entré en combat. */
    public Appearance afterFight() {
        return end == End.LOGOUT || cursed() || incarnated() ? this : revealed();
    }

    /** Il reprend son dessin et garde sa taille. */
    public Appearance revealed() {
        return new Appearance(OptionalInt.empty(), scale);
    }
}
