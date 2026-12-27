package fr.emu129.protocol.outgoing;

import java.util.Objects;
import java.util.Optional;

/** Un marchand déconnecté tel qu'il apparaît dans GM. Couleurs en RGB, -1 pour la couleur par défaut. */
public record MerchantView(int cellId, int orientation, long id, String name, int skin, int scale, int primaryColor,
                           int secondaryColor, int tertiaryColor, ItemView.Accessories accessories,
                           Optional<GuildBadge> guild)
        implements ActorView {

    private static final int MERCHANT_TYPE = -5;
    /** Dessin posé au-dessus du personnage : le magasin. */
    private static final int SHOP_CLIP = 0;

    public MerchantView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(guild, "guild");
    }

    /** Sans guilde. */
    public MerchantView(int cellId, int orientation, long id, String name, int skin, int scale, int primaryColor,
                        int secondaryColor, int tertiaryColor, ItemView.Accessories accessories) {
        this(cellId, orientation, id, name, skin, scale, primaryColor, secondaryColor, tertiaryColor, accessories,
                Optional.empty());
    }

    /** cellule;orientation;0;id;nom;-5;apparence^taille;c1;c2;c3;équipement;guilde;blason;dessin. */
    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(MERCHANT_TYPE)
                .append(';').append(skin).append('^').append(scale)
                .append(';').append(CharacterSummary.color(primaryColor))
                .append(';').append(CharacterSummary.color(secondaryColor))
                .append(';').append(CharacterSummary.color(tertiaryColor))
                .append(';').append(accessories.encode())
                .append(';').append(GuildBadge.encode(guild)).append(';').append(SHOP_CLIP);
    }
}
