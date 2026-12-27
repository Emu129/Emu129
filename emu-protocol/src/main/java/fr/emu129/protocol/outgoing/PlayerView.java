package fr.emu129.protocol.outgoing;

import java.util.Objects;
import java.util.Optional;

/**
 * Un personnage tel qu'il apparaît dans GM. Couleurs en RGB, -1 pour la couleur par défaut.
 *
 * @param alignment 0 neutre, 1 Bonta, 2 Brâkmar
 * @param mount     race de la dragodinde chevauchée, 0 à pied
 * @param title     titre porté, « numéro » ou « numéro*paramètre » ; vide sans titre
 * @param restrictions   ce que les autres ne peuvent pas faire avec lui, bits du client (tombe, fantôme)
 * @param chameleonMount la dragodinde chevauchée est caméléone : elle prend les couleurs du personnage
 * @param follower       dessin du personnage qui marche derrière lui, 0 pour personne
 * @param guild          nom et blason de sa guilde ; vide s'il n'en a pas
 */
public record PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                        int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                        int tertiaryColor, ItemView.Accessories accessories, int mount, String title,
                        boolean chameleonMount, int restrictions, int follower,
                        Optional<GuildBadge> guild)
        implements ActorView {

    private static final int RESTRICTIONS_RADIX = 36;

    public PlayerView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(guild, "guild");
    }

    /** Sans guilde. */
    public PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                      int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                      int tertiaryColor, ItemView.Accessories accessories, int mount, String title,
                      boolean chameleonMount, int restrictions, int follower) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, alignment, level, primaryColor,
                secondaryColor, tertiaryColor, accessories, mount, title, chameleonMount, restrictions, follower,
                Optional.empty());
    }

    /** Sans restriction ni suiveur. */
    public PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                      int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                      int tertiaryColor, ItemView.Accessories accessories, int mount, String title,
                      boolean chameleonMount) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, alignment, level, primaryColor,
                secondaryColor, tertiaryColor, accessories, mount, title, chameleonMount, 0, 0);
    }

    /** Sur une dragodinde ordinaire. */
    public PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                      int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                      int tertiaryColor, ItemView.Accessories accessories, int mount, String title) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, alignment, level, primaryColor,
                secondaryColor, tertiaryColor, accessories, mount, title, false);
    }

    /** Sans titre. */
    public PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                      int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                      int tertiaryColor, ItemView.Accessories accessories, int mount) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, alignment, level, primaryColor,
                secondaryColor, tertiaryColor, accessories, mount, "");
    }

    /** À pied. */
    public PlayerView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                      int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                      int tertiaryColor, ItemView.Accessories accessories) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, alignment, level, primaryColor,
                secondaryColor, tertiaryColor, accessories, 0);
    }

    /**
     * cellule;orientation;0;id;nom;classe[,titre];apparence^taille[,suiveur^taille];
     * genre;alignement,0,0,niveau+id;c1;c2;c3;équipement;
     * aura;émote;durée;guilde;blason;restrictions;dragodinde;.
     */
    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(breedId).append(title.isEmpty() ? "" : "," + title)
                .append(';').append(skin).append('^').append(scale)
                .append(follower > 0 ? "," + follower + "^100" : "")
                .append(';').append(genderId)
                .append(';').append(alignment).append(",0,0,").append(level + id)
                .append(';').append(CharacterSummary.color(primaryColor))
                .append(';').append(CharacterSummary.color(secondaryColor))
                .append(';').append(CharacterSummary.color(tertiaryColor))
                .append(';').append(accessories.encode())
                .append(';').append(aura())
                .append(";;;").append(GuildBadge.encode(guild)).append(';')
                .append(Integer.toString(restrictions, RESTRICTIONS_RADIX)).append(';')
                .append(mount(mount, chameleonMount, primaryColor, secondaryColor, tertiaryColor)).append(";;");
    }

    /** Aura des personnages de haut niveau : 1 dès le niveau 100, 2 au niveau 200. */
    int aura() {
        if (level >= 200) {
            return 2;
        }
        return level >= 100 ? 1 : 0;
    }

    /**
     * La dragodinde chevauchée, telle que le client la lit dans GM : sa race, vide à pied. Une caméléone ajoute
     * les couleurs du cavalier, « race,c1,c2,c3 » en hexadécimal (vide pour la couleur par défaut).
     */
    static String mount(int model, boolean chameleon, int primaryColor, int secondaryColor, int tertiaryColor) {
        if (model <= 0) {
            return "";
        }
        if (!chameleon) {
            return String.valueOf(model);
        }
        return model + "," + chameleonColor(primaryColor) + "," + chameleonColor(secondaryColor) + ","
                + chameleonColor(tertiaryColor);
    }

    private static String chameleonColor(int rgb) {
        return rgb < 0 ? "" : Integer.toHexString(rgb);
    }
}
