package fr.emu129.domain.merchant;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un personnage déconnecté qui tient son magasin sur une carte. */
public record MerchantStand(CharacterId owner, MapPosition position, Orientation orientation) {

    /** Marchands en même temps sur une carte. */
    public static final int MAX_PER_MAP = 5;

    public MerchantStand {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(orientation, "orientation");
    }
}
