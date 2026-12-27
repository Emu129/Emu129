package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Un personnage dans GM pendant un combat :
 * cellule;orientation;0;id;nom;classe;apparence^taille;genre;niveau;alignement,0,grade,id;c1;c2;c3;équipement;
 * vie;PA;PM;neutre;terre;feu;eau;air;esquive PA;esquive PM;équipe;monture; (la monture : race de la
 * dragodinde chevauchée, vide à pied ; une caméléone ajoute les couleurs du personnage).
 */
public record PlayerFighterView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                                int genderId, int level, int alignment, int primaryColor, int secondaryColor,
                                int tertiaryColor, ItemView.Accessories accessories, FighterStats stats,
                                int mount, boolean chameleonMount, int grade)
        implements ActorView {

    public PlayerFighterView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(stats, "stats");
    }

    /** Sans ailes. */
    public PlayerFighterView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                             int genderId, int level, int alignment, int primaryColor, int secondaryColor,
                             int tertiaryColor, ItemView.Accessories accessories, FighterStats stats, int mount,
                             boolean chameleonMount) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, level, alignment, primaryColor,
                secondaryColor, tertiaryColor, accessories, stats, mount, chameleonMount, 0);
    }

    /** Sur une dragodinde ordinaire. */
    public PlayerFighterView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                             int genderId, int level, int alignment, int primaryColor, int secondaryColor,
                             int tertiaryColor, ItemView.Accessories accessories, FighterStats stats, int mount) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, level, alignment, primaryColor,
                secondaryColor, tertiaryColor, accessories, stats, mount, false);
    }

    public PlayerFighterView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                             int genderId, int level, int alignment, int primaryColor, int secondaryColor,
                             int tertiaryColor, ItemView.Accessories accessories, FighterStats stats) {
        this(cellId, orientation, id, name, breedId, skin, scale, genderId, level, alignment, primaryColor,
                secondaryColor, tertiaryColor, accessories, stats, 0);
    }

    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(breedId)
                .append(';').append(skin).append('^').append(scale)
                .append(';').append(genderId)
                .append(';').append(level)
                .append(';').append(alignment).append(",0,").append(grade).append(',').append(id)
                .append(';').append(CharacterSummary.color(primaryColor))
                .append(';').append(CharacterSummary.color(secondaryColor))
                .append(';').append(CharacterSummary.color(tertiaryColor))
                .append(';').append(accessories.encode())
                .append(';').append(stats.life())
                .append(';').append(stats.actionPoints())
                .append(';').append(stats.movementPoints())
                .append(';').append(stats.neutral())
                .append(';').append(stats.earth())
                .append(';').append(stats.fire())
                .append(';').append(stats.water())
                .append(';').append(stats.air())
                .append(';').append(stats.dodgeActionPoints())
                .append(';').append(stats.dodgeMovementPoints())
                .append(';').append(stats.team())
                .append(';')
                .append(PlayerView.mount(mount, chameleonMount, primaryColor, secondaryColor, tertiaryColor))
                // dernier champ propre à Emu129 : les résistances fixes, que le client 1.29 d'origine ignore
                .append(';').append(stats.fixed().encode());
    }
}
